// The phone's own credential, separate from the one Claude uses (13.11, question 1).
// Pairing: Google sign-in in the system browser, a one-time code back to the app (PKCE), then a long
// device token. Only the hash of the token is stored, and it can be revoked.
import { ensureSchema, randomToken, sha256Hex } from "./db";

type Env = Cloudflare.Env;
const APP_REDIRECT = "rephus://pair";
const COOKIE = "__Host-rephus-pair";
const B64URL_43 = /^[A-Za-z0-9_-]{43}$/;

const b64url = (buf: ArrayBuffer) =>
  btoa(String.fromCharCode(...new Uint8Array(buf))).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const s256 = async (v: string) => b64url(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(v)));
const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json", "Cache-Control": "no-store" } });

/** GET /pair/start?challenge=...: sends the person to Google. */
export async function pairStart(req: Request, env: Env): Promise<Response> {
  const url = new URL(req.url);
  const challenge = url.searchParams.get("challenge") ?? "";
  if (!B64URL_43.test(challenge)) return new Response("Bad challenge", { status: 400 });
  await ensureSchema(env.DB);
  const now = Date.now();
  await env.DB.prepare("DELETE FROM pairing WHERE expires_at < ?1").bind(now).run();
  const state = "pair." + randomToken(24);
  await env.DB.prepare("INSERT INTO pairing (hash, kind, challenge, expires_at) VALUES (?1, 'state', ?2, ?3)")
    .bind(await sha256Hex(state), challenge, now + 10 * 60_000).run();
  const g = new URL("https://accounts.google.com/o/oauth2/v2/auth");
  g.searchParams.set("client_id", env.GOOGLE_CLIENT_ID);
  g.searchParams.set("redirect_uri", `${url.origin}/callback`);
  g.searchParams.set("response_type", "code");
  g.searchParams.set("scope", "openid email");
  g.searchParams.set("state", state);
  g.searchParams.set("prompt", "select_account");
  return new Response(null, {
    status: 302,
    headers: { Location: g.toString(), "Set-Cookie": `${COOKIE}=${state}; Path=/; Secure; HttpOnly; SameSite=Lax; Max-Age=600` },
  });
}

const page = (body: string, status = 200) =>
  new Response(`<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><body style="font-family:sans-serif;max-width:30rem;margin:2rem auto;padding:0 1rem">${body}</body>`,
    { status, headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-store", "Set-Cookie": `${COOKIE}=; Path=/; Secure; HttpOnly; SameSite=Lax; Max-Age=0` } });

/** Google sent the person back (the shared /callback route, state starting with "pair."). */
export async function pairCallback(req: Request, env: Env): Promise<Response> {
  const url = new URL(req.url);
  const state = url.searchParams.get("state") ?? "";
  const cookie = /(?:^|; )__Host-rephus-pair=([^;]+)/.exec(req.headers.get("Cookie") ?? "")?.[1];
  if (!cookie || cookie !== state) return page("<p>Esta página expirou ou foi aberta em outro navegador. Volte ao Rephus e tente de novo.</p>", 400);
  await ensureSchema(env.DB);
  const hash = await sha256Hex(state);
  const row = await env.DB.prepare("SELECT challenge, expires_at FROM pairing WHERE hash = ?1 AND kind = 'state'").bind(hash).first<{ challenge: string; expires_at: number }>();
  await env.DB.prepare("DELETE FROM pairing WHERE hash = ?1").bind(hash).run();
  if (!row || row.expires_at < Date.now()) return page("<p>Esta página expirou. Volte ao Rephus e tente de novo.</p>", 400);
  const code = url.searchParams.get("code");
  if (url.searchParams.get("error") || !code) return page("<p>O login foi cancelado.</p>", 400);

  const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      code, client_id: env.GOOGLE_CLIENT_ID, client_secret: env.GOOGLE_CLIENT_SECRET,
      redirect_uri: `${url.origin}/callback`, grant_type: "authorization_code",
    }),
  });
  if (!tokenRes.ok) return page("<p>O login com o Google falhou.</p>", 502);
  const { access_token } = (await tokenRes.json()) as { access_token: string };
  const infoRes = await fetch("https://openidconnect.googleapis.com/v1/userinfo", { headers: { Authorization: `Bearer ${access_token}` } });
  if (!infoRes.ok) return page("<p>O login com o Google falhou.</p>", 502);
  const info = (await infoRes.json()) as { email?: string; email_verified?: boolean };
  if (!info.email || info.email_verified !== true || info.email.toLowerCase() !== env.ALLOWED_EMAIL.toLowerCase()) {
    return page("<p>Esta conta não tem acesso.</p>", 403);
  }
  const once = randomToken(24);
  await env.DB.prepare("INSERT INTO pairing (hash, kind, challenge, expires_at) VALUES (?1, 'code', ?2, ?3)")
    .bind(await sha256Hex(once), row.challenge, Date.now() + 5 * 60_000).run();
  const back = `${APP_REDIRECT}?code=${once}`;
  // A page with a button: a redirect to a custom scheme without a tap can be blocked by the browser.
  return page(`<h1>Conta confirmada</h1><p><a href="${back}" style="display:inline-block;padding:.8rem 1.2rem;background:#E0443E;color:#fff;border-radius:.6rem;text-decoration:none">Voltar ao Rephus</a></p><script>location.href=${JSON.stringify(back)}</script>`);
}

/** POST /pair/token {code, verifier} → {token} */
export async function pairToken(req: Request, env: Env): Promise<Response> {
  const body = (await req.json().catch(() => null)) as { code?: string; verifier?: string } | null;
  if (!body?.code || !body.verifier || body.verifier.length < 43 || body.verifier.length > 128) return json({ error: "bad_request" }, 400);
  await ensureSchema(env.DB);
  const hash = await sha256Hex(body.code);
  const row = await env.DB.prepare("SELECT challenge, expires_at FROM pairing WHERE hash = ?1 AND kind = 'code'").bind(hash).first<{ challenge: string; expires_at: number }>();
  await env.DB.prepare("DELETE FROM pairing WHERE hash = ?1").bind(hash).run(); // one use only
  if (!row || row.expires_at < Date.now() || (await s256(body.verifier)) !== row.challenge) return json({ error: "invalid_grant" }, 400);
  const token = randomToken(32);
  const now = Date.now();
  await env.DB.prepare("INSERT INTO devices (hash, created_at, last_seen) VALUES (?1, ?2, ?2)").bind(await sha256Hex(token), now).run();
  return json({ token });
}

/** The device hash when the request carries a valid device token, else null. */
export async function deviceHash(req: Request, env: Env): Promise<string | null> {
  const m = /^Bearer (\S{20,200})$/.exec(req.headers.get("Authorization") ?? "");
  if (!m) return null;
  await ensureSchema(env.DB);
  const hash = await sha256Hex(m[1]);
  const row = await env.DB.prepare("SELECT hash FROM devices WHERE hash = ?1").bind(hash).first();
  if (!row) return null;
  await env.DB.prepare("UPDATE devices SET last_seen = ?2 WHERE hash = ?1").bind(hash, Date.now()).run();
  return hash;
}

export const unauthorized = () => json({ error: "unauthorized" }, 401);
export { json };
