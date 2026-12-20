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
