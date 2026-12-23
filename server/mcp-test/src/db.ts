// D1 storage for the Rephus server: the task mirror, the device tokens, the diary and the change log.
// The phone is the source of truth; everything here is a copy or a queue.

export const SCHEMA = [
  `CREATE TABLE IF NOT EXISTS tasks (id INTEGER PRIMARY KEY, version INTEGER NOT NULL, updated_at INTEGER NOT NULL, data TEXT NOT NULL)`,
  `CREATE TABLE IF NOT EXISTS meta (key TEXT PRIMARY KEY, value TEXT NOT NULL)`,
  `CREATE TABLE IF NOT EXISTS devices (hash TEXT PRIMARY KEY, created_at INTEGER NOT NULL, last_seen INTEGER NOT NULL)`,
  `CREATE TABLE IF NOT EXISTS pairing (hash TEXT PRIMARY KEY, kind TEXT NOT NULL, challenge TEXT NOT NULL, expires_at INTEGER NOT NULL)`,
  `CREATE TABLE IF NOT EXISTS diary (id TEXT PRIMARY KEY, topic TEXT NOT NULL, text TEXT NOT NULL, updated_at INTEGER NOT NULL)`,
  `CREATE TABLE IF NOT EXISTS batches (id TEXT PRIMARY KEY, at INTEGER NOT NULL, reason TEXT NOT NULL, actor TEXT NOT NULL, status TEXT NOT NULL)`,
  `CREATE TABLE IF NOT EXISTS batch_items (batch_id TEXT NOT NULL, task_id INTEGER NOT NULL, base_version INTEGER NOT NULL, changes TEXT NOT NULL, status TEXT NOT NULL)`,
  `CREATE TABLE IF NOT EXISTS proposals (id TEXT PRIMARY KEY, batch_id TEXT NOT NULL, kind TEXT NOT NULL, task_id INTEGER NOT NULL, base_version INTEGER NOT NULL, payload TEXT NOT NULL, status TEXT NOT NULL, created_at INTEGER NOT NULL, decided_at INTEGER NOT NULL, note TEXT NOT NULL)`,
];

let ready: Promise<unknown> | undefined;
export function ensureSchema(db: D1Database): Promise<unknown> {
  ready ??= db.batch(SCHEMA.map((s) => db.prepare(s)));
  return ready;
}

export const sha256Hex = async (text: string) =>
  [...new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text)))]
    .map((b) => b.toString(16).padStart(2, "0")).join("");

export const randomToken = (bytes = 32) => {
  const a = crypto.getRandomValues(new Uint8Array(bytes));
  return btoa(String.fromCharCode(...a)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
};

// ---- what the phone sends about a task: no notes, no voice, no obstacle, no plan ----
export type SyncTask = {
  id: number; version: number; updatedAt: number;
  title: string; firstStep: string; hour: number; minute: number; days: number[];
  area: string; important: boolean; every: number; due: number;
  nextAt: number; pending: boolean; startedAt: number; postponed: number; flexible: boolean;
};

const int = (v: unknown, min = 0, max = 2_000_000_000_000_0) =>
  typeof v === "number" && Number.isFinite(v) ? Math.min(max, Math.max(min, Math.trunc(v))) : min;
const str = (v: unknown, max: number) => (typeof v === "string" ? v.slice(0, max) : "");

/** Null when the body is not a list of tasks. Anything else is trimmed to safe limits. */
export function parseSync(body: unknown): SyncTask[] | null {
  const list = (body as { tasks?: unknown })?.tasks;
  if (!Array.isArray(list) || list.length > 500) return null;
  const seen = new Set<number>();
  const out: SyncTask[] = [];
  for (const raw of list) {
    const t = raw as Record<string, unknown>;
    const id = int(t.id, 0, 2_000_000_000);
    if (id < 1 || seen.has(id)) return null;
    seen.add(id);
    out.push({
      id, version: int(t.version, 1, 2_000_000_000), updatedAt: int(t.updatedAt),
      title: str(t.title, 200), firstStep: str(t.firstStep, 200),
      hour: int(t.hour, 0, 23), minute: int(t.minute, 0, 59),
      days: Array.isArray(t.days) ? [...new Set(t.days.map((d) => int(d, 1, 7)))].sort() : [],
      area: str(t.area, 40), important: t.important === true, every: int(t.every, 0, 365), due: int(t.due),
      nextAt: int(t.nextAt), pending: t.pending === true, startedAt: int(t.startedAt),
      postponed: int(t.postponed, 0, 1000), flexible: t.flexible === true,
    });
  }
  return out;
}

/** Replaces the mirror with the phone's list. An older version never overwrites a newer one. */
export async function applySync(db: D1Database, tasks: SyncTask[], now: number) {
  const stored = await db.prepare("SELECT id, version FROM tasks").all<{ id: number; version: number }>();
  const versions = new Map(stored.results.map((r) => [r.id, r.version]));
  const incoming = new Set(tasks.map((t) => t.id));
  const stmts: D1PreparedStatement[] = [];
  let changed = 0;
  for (const t of tasks) {
    const have = versions.get(t.id);
    if (have !== undefined && have >= t.version) continue;
    changed++;
    stmts.push(
      db.prepare("INSERT INTO tasks (id, version, updated_at, data) VALUES (?1, ?2, ?3, ?4) ON CONFLICT(id) DO UPDATE SET version = ?2, updated_at = ?3, data = ?4")
        .bind(t.id, t.version, t.updatedAt, JSON.stringify(t)),
    );
  }
  for (const id of versions.keys()) {
    if (!incoming.has(id)) { changed++; stmts.push(db.prepare("DELETE FROM tasks WHERE id = ?1").bind(id)); }
  }
  stmts.push(db.prepare("INSERT INTO meta (key, value) VALUES ('synced_at', ?1) ON CONFLICT(key) DO UPDATE SET value = ?1").bind(String(now)));
  if (changed > 0) {
    stmts.push(db.prepare("INSERT INTO meta (key, value) VALUES ('changed_at', ?1) ON CONFLICT(key) DO UPDATE SET value = ?1").bind(String(now)));
  }
  await db.batch(stmts);
  return { tasks: tasks.length, changed };
}

export async function metaNumber(db: D1Database, key: string): Promise<number> {
  const row = await db.prepare("SELECT value FROM meta WHERE key = ?1").bind(key).first<{ value: string }>();
  return row ? Number(row.value) : 0;
}

// ---- diary (13.7): short, dated, by topic, at most 8000 characters in total ----
export const DIARY_LIMIT = 8000;

export async function diaryEntries(db: D1Database) {
  return (await db.prepare("SELECT id, topic, text, updated_at FROM diary ORDER BY topic, updated_at").all<{ id: string; topic: string; text: string; updated_at: number }>()).results;
}

/** Empty text deletes the entry. Returns an error text when the total would pass the limit. */
export async function writeDiary(db: D1Database, id: string, topic: string, text: string, now: number): Promise<string | null> {
  if (text === "") {
    await db.prepare("DELETE FROM diary WHERE id = ?1").bind(id).run();
    return null;
  }
  const others = await db.prepare("SELECT COALESCE(SUM(LENGTH(text) + LENGTH(topic)), 0) AS n FROM diary WHERE id != ?1").bind(id).first<{ n: number }>();
  if ((others?.n ?? 0) + text.length + topic.length > DIARY_LIMIT) {
    return `O diário passaria de ${DIARY_LIMIT} caracteres. Resuma ou apague entradas antigas antes de escrever.`;
  }
  await db.prepare("INSERT INTO diary (id, topic, text, updated_at) VALUES (?1, ?2, ?3, ?4) ON CONFLICT(id) DO UPDATE SET topic = ?2, text = ?3, updated_at = ?4")
    .bind(id, topic, text, now).run();
  return null;
}

// ---- proposals (13.4, 13.5, 13.11): Claude proposes, the phone decides ----
export const PROPOSAL_TTL_MS = 48 * 3_600_000;
export const MAX_ITEMS = 10;
export const MAX_CREATES = 3;

export type Item =
  | { kind: "create"; taskId: 0; baseVersion: 0; payload: { title: string; firstStep: string; hour: number; minute: number; days: number[]; area: string; due: number } }
  | { kind: "move"; taskId: number; baseVersion: number; payload: { hour?: number; minute?: number; due?: number } }
  | { kind: "step"; taskId: number; baseVersion: number; payload: { firstStep: string } };

/** What Claude may propose (13.5): create (up to 3 a batch), move time or deadline, set the first step. Never delete or finish. */
export function parseProposal(
  args: Record<string, unknown>,
  versions: Map<number, number>,
): { reason: string; items: Item[] } | { error: string } {
  const reason = str(args.motivo, 300).trim();
  if (!reason) return { error: "Escreva o motivo do lote em uma frase em 'motivo'." };
  const raw = args.itens;
  if (!Array.isArray(raw) || raw.length < 1 || raw.length > MAX_ITEMS) return { error: `Mande de 1 a ${MAX_ITEMS} itens em 'itens'.` };
  const items: Item[] = [];
  let creates = 0;
  for (const [n, r] of raw.entries()) {
    const it = (r ?? {}) as Record<string, unknown>;
    const at = `item ${n + 1}`;
    const kind = it.tipo;
    if (kind === "criar") {
      if (++creates > MAX_CREATES) return { error: `No máximo ${MAX_CREATES} tarefas novas por lote.` };
      const title = str(it.titulo, 200).trim();
      if (!title) return { error: `${at}: falta o título.` };
      const hour = it.hora, minute = it.minuto ?? 0;
      if (!Number.isInteger(hour) || (hour as number) < 0 || (hour as number) > 23) return { error: `${at}: 'hora' deve ser de 0 a 23.` };
      if (!Number.isInteger(minute) || (minute as number) < 0 || (minute as number) > 59) return { error: `${at}: 'minuto' deve ser de 0 a 59.` };
      const days = Array.isArray(it.dias_da_semana) ? [...new Set(it.dias_da_semana.map((d) => int(d, 1, 7)))].sort() : [];
      const due = typeof it.prazo_dia === "string" ? Math.floor(Date.parse(it.prazo_dia) / 86_400_000) : 0;
      if (it.prazo_dia !== undefined && (Number.isNaN(due) || due < 1)) return { error: `${at}: 'prazo_dia' deve ser uma data AAAA-MM-DD.` };
      items.push({ kind: "create", taskId: 0, baseVersion: 0, payload: { title, firstStep: str(it.primeiro_passo, 200).trim(), hour: hour as number, minute: minute as number, days, area: str(it.area, 30), due } });
    } else if (kind === "mover" || kind === "primeiro_passo") {
      const id = it.tarefa_id, base = it.versao_base;
      if (!Number.isInteger(id) || !Number.isInteger(base)) return { error: `${at}: informe 'tarefa_id' e 'versao_base' (a versão lida em ler_tarefas).` };
      const current = versions.get(id as number);
      if (current === undefined) return { error: `${at}: não existe a tarefa ${id}.` };
      if (current !== base) return { error: `${at}: a tarefa ${id} mudou (versão ${current}, você citou ${base}). Leia de novo.` };
      if (kind === "primeiro_passo") {
        const step = str(it.texto, 200).trim();
        if (!step) return { error: `${at}: falta o 'texto' do primeiro passo.` };
        items.push({ kind: "step", taskId: id as number, baseVersion: base as number, payload: { firstStep: step } });
      } else {
        const payload: { hour?: number; minute?: number; due?: number } = {};
        if (it.hora !== undefined) {
          if (!Number.isInteger(it.hora) || (it.hora as number) < 0 || (it.hora as number) > 23) return { error: `${at}: 'hora' deve ser de 0 a 23.` };
          const m = it.minuto ?? 0;
          if (!Number.isInteger(m) || (m as number) < 0 || (m as number) > 59) return { error: `${at}: 'minuto' deve ser de 0 a 59.` };
          payload.hour = it.hora as number; payload.minute = m as number;
        }
        if (it.prazo_dia !== undefined) {
          const d = typeof it.prazo_dia === "string" ? Math.floor(Date.parse(it.prazo_dia) / 86_400_000) : NaN;
          if (Number.isNaN(d) || d < 1) return { error: `${at}: 'prazo_dia' deve ser uma data AAAA-MM-DD.` };
          payload.due = d;
        }
        if (payload.hour === undefined && payload.due === undefined) return { error: `${at}: diga a nova 'hora' ou o novo 'prazo_dia'.` };
        items.push({ kind: "move", taskId: id as number, baseVersion: base as number, payload });
      }
    } else {
      return { error: `${at}: 'tipo' deve ser criar, mover ou primeiro_passo. Apagar e concluir não são permitidos.` };
    }
  }
  // "agir": moves and first steps may be applied by the app on its own, if the person turned that on there (13.5, 13.1).
  if (args.agir === true) for (const i of items) if (i.kind !== "create") (i.payload as Record<string, unknown>).auto = true;
  return { reason, items };
}

export async function saveProposal(db: D1Database, actor: string, reason: string, items: Item[], now: number): Promise<string> {
  const batch = randomToken(9);
  await db.batch([
    db.prepare("INSERT INTO batches (id, at, reason, actor, status) VALUES (?1, ?2, ?3, ?4, 'pending')").bind(batch, now, reason, actor),
    ...items.map((i) =>
      db.prepare("INSERT INTO proposals (id, batch_id, kind, task_id, base_version, payload, status, created_at, decided_at, note) VALUES (?1, ?2, ?3, ?4, ?5, ?6, 'pending', ?7, 0, '')")
        .bind(randomToken(9), batch, i.kind, i.taskId, i.baseVersion, JSON.stringify(i.payload), now)),
  ]);
  return batch;
}

export type ProposalRow = { id: string; batch_id: string; kind: string; task_id: number; base_version: number; payload: string; status: string; created_at: number; decided_at: number; note: string; reason: string };

/** Pending items older than 48 hours expire before anyone reads the queue. */
export async function expireOld(db: D1Database, now: number) {
  await db.prepare("UPDATE proposals SET status = 'expired', decided_at = ?1 WHERE status = 'pending' AND created_at < ?2").bind(now, now - PROPOSAL_TTL_MS).run();
}

export async function pendingQueue(db: D1Database, now: number) {
  await expireOld(db, now);
  const rows = (await db.prepare(
    "SELECT p.*, b.reason FROM proposals p JOIN batches b ON b.id = p.batch_id WHERE p.status = 'pending' ORDER BY p.created_at, p.rowid",
  ).all<ProposalRow>()).results;
  return rows.map((r) => ({ id: r.id, kind: r.kind, taskId: r.task_id, baseVersion: r.base_version, payload: JSON.parse(r.payload), reason: r.reason, createdAt: r.created_at }));
}

/** The phone says what became of an item. Only a pending item can be decided, once. */
export async function decide(db: D1Database, id: string, status: string, note: string, now: number): Promise<boolean> {
  if (!["approved", "rejected", "stale"].includes(status)) return false;
  const done = await db.prepare("UPDATE proposals SET status = ?2, note = ?3, decided_at = ?4 WHERE id = ?1 AND status = 'pending'")
    .bind(id, status, note.slice(0, 300), now).run();
  return (done.meta.changes ?? 0) > 0;
}
