// Rephus MCP test server (milestones 1 and 2 of the v2 contract).
// One tool, `ping`. Sign-in with Google; only ALLOWED_EMAIL gets a token.
import { deviceHash, json as jsonResponse, pairCallback, pairStart, pairToken, unauthorized } from "./device";
import { applySync, decide, ensureSchema, metaNumber, parseSync, pendingQueue } from "./db";
import { TOOLS, callTool } from "./tools";
import {
  AuthorizationError,
  CimdFetchError,
  authorizationErrorRedirect,
  OAuthAuthorizationServer,
  OAuthResourceServer,
} from "@cloudflare/workers-oauth-provider";

type Props = { email: string };

const SCOPES = ["mcp:read"];

// Built per origin (and cached) so the same code runs on any workers.dev name or custom domain.
function stack(origin: string) {
  let s = cache.get(origin);
  if (s) return s;
  const resource = `${origin}/mcp`;
  const authorizationServer = new OAuthAuthorizationServer<Env>({
    issuer: origin,
    resources: [resource],
    scopesSupported: SCOPES,
    clientIdMetadataDocumentEnabled: true,
    clientRegistrationEndpoint: "/oauth/register",
  });
  const mcp = new OAuthResourceServer<Env, Props>({
    resourceMetadata: { resource, authorization_servers: [origin] },
    requiredScopes: SCOPES,
    validateToken: (e) => (res, token) => authorizationServer.validateToken(res, token, e),
    handler: { fetch: (request, e, ctx) => handleMcp(request, ctx.props as Props, e) },
  });
  s = { authorizationServer, mcp };
  cache.set(origin, s);
  return s;
}
const cache = new Map<string, { authorizationServer: OAuthAuthorizationServer<Env>; mcp: OAuthResourceServer<Env, Props> }>();

const esc = (s: string) => s.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);
const html = (body: string, status = 200, headers?: Headers) => {
  const h = headers ?? new Headers();
  h.set("Content-Type", "text/html; charset=utf-8");
  return new Response(body, { status, headers: h });
};

function consentPage(d: { clientName: string; clientDomain?: string; redirectHost: string; redirectIsLoopback: boolean; scope: string[] }, handle: string) {
  const origin = d.clientDomain
    ? `Published by <strong>${esc(d.clientDomain)}</strong>.`
    : "This app registered itself; its name is not verified.";
  const scopes = d.scope
    .map((s) => `<label><input type="checkbox" name="scope" value="${esc(s)}" checked> ${esc(s)}</label>`)
    .join("<br>");
  return `<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Rephus test server</title>
<body style="font-family:sans-serif;max-width:32rem;margin:2rem auto;padding:0 1rem">
<h1>Allow ${esc(d.clientName)}?</h1>
<p>${origin} Access will be sent to <strong>${esc(d.redirectHost)}</strong>.</p>
${d.redirectIsLoopback ? "<p><strong>This sends access to an app on your computer.</strong></p>" : ""}
<form method="post"><input type="hidden" name="handle" value="${esc(handle)}">${scopes}
<p><button name="decision" value="approve">Allow and sign in with Google</button>
<button name="decision" value="deny">Deny</button></p></form></body>`;
}

const b64url = (buf: ArrayBuffer) =>
  btoa(String.fromCharCode(...new Uint8Array(buf))).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const s256 = async (v: string) => b64url(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(v)));

async function authorize(req: Request, e: Env): Promise<Response> {
  const oauth = stack(new URL(req.url).origin).authorizationServer.getOAuthApi(e);
  try {
    if (req.method === "GET") {
      const request = await oauth.parseAuthRequest(req);
      const details = await oauth.describeConsent(request);
      const consent = await oauth.beginConsent(request);
      return html(consentPage(details, consent.handle), 200, consent.headers);
    }
    if (req.method === "POST") {
      const form = await req.formData();
      const handle = String(form.get("handle"));
      if (form.get("decision") !== "approve") {
        const denied = await oauth.denyConsent(req, handle);
        return new Response(null, { status: 302, headers: denied.headers });
      }
      const approved = await oauth.approveConsent(req, handle, { scope: form.getAll("scope").map(String) });
      const verifier = crypto.randomUUID() + crypto.randomUUID();
      const { state, headers } = await oauth.beginUpstream(approved.request, {
        data: { verifier },
        headers: approved.headers,
      });
      const g = new URL("https://accounts.google.com/o/oauth2/v2/auth");
      g.searchParams.set("client_id", e.GOOGLE_CLIENT_ID);
      g.searchParams.set("redirect_uri", `${new URL(req.url).origin}/callback`);
      g.searchParams.set("response_type", "code");
      g.searchParams.set("scope", "openid email");
      g.searchParams.set("state", state);
      g.searchParams.set("code_challenge", await s256(verifier));
      g.searchParams.set("code_challenge_method", "S256");
      headers.set("Location", g.toString());
      return new Response(null, { status: 302, headers });
    }
    return new Response("Method not allowed", { status: 405 });
  } catch (error) {
    return renderError(error);
  }
}

async function callback(req: Request, e: Env): Promise<Response> {
  if ((new URL(req.url).searchParams.get("state") ?? "").startsWith("pair.")) return pairCallback(req, e);
  const oauth = stack(new URL(req.url).origin).authorizationServer.getOAuthApi(e);
  try {
    const { request: original, data, headers } = await oauth.finishUpstream<{ verifier: string }>(req);
    const params = new URL(req.url).searchParams;
    if (params.get("error") || !params.get("code")) {
      headers.set("Location", authorizationErrorRedirect(original, "access_denied"));
      return new Response(null, { status: 302, headers });
    }
    const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({
        code: params.get("code")!,
        client_id: e.GOOGLE_CLIENT_ID,
        client_secret: e.GOOGLE_CLIENT_SECRET,
        redirect_uri: `${new URL(req.url).origin}/callback`,
        grant_type: "authorization_code",
        code_verifier: data.verifier,
      }),
    });
    if (!tokenRes.ok) return html("Google sign-in failed.", 502, headers);
    const { access_token } = (await tokenRes.json()) as { access_token: string };
    const infoRes = await fetch("https://openidconnect.googleapis.com/v1/userinfo", {
      headers: { Authorization: `Bearer ${access_token}` },
    });
    if (!infoRes.ok) return html("Google sign-in failed.", 502, headers);
    const info = (await infoRes.json()) as { email?: string; email_verified?: boolean };
    // Only the maintainer's e-mail gets a token. The Google token is never stored.
    if (!info.email || info.email_verified !== true || info.email.toLowerCase() !== e.ALLOWED_EMAIL.toLowerCase()) {
      headers.set("Location", authorizationErrorRedirect(original, "access_denied"));
      return new Response(null, { status: 302, headers });
    }
    const { redirectTo } = await oauth.completeAuthorization({
      request: original,
      userId: info.email.toLowerCase(),
      metadata: {},
      scope: original.scope,
      props: { email: info.email.toLowerCase() } satisfies Props,
    });
    headers.set("Location", redirectTo);
    return new Response(null, { status: 302, headers });
  } catch (error) {
    return renderError(error);
  }
}

function renderError(error: unknown): Response {
  if (error instanceof AuthorizationError && error.redirectTo) return Response.redirect(error.redirectTo, 302);
  if (error instanceof AuthorizationError || error instanceof CimdFetchError) {
    const message = error instanceof AuthorizationError ? error.description : "This app could not be verified.";
    return new Response(message, { status: 400, headers: { "Content-Type": "text/plain; charset=utf-8" } });
  }
  throw error;
}

// ---- MCP (Streamable HTTP, stateless, JSON responses) ----
const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

async function handleMcp(request: Request, props: Props, e: Env): Promise<Response> {
  if (request.method !== "POST") return new Response("Method not allowed", { status: 405, headers: { Allow: "POST" } });
  let msg: any;
  try { msg = await request.json(); } catch { return json({ jsonrpc: "2.0", id: null, error: { code: -32700, message: "Parse error" } }, 400); }
  if (Array.isArray(msg)) return json({ jsonrpc: "2.0", id: null, error: { code: -32600, message: "Batches not supported" } }, 400);
  if (msg.id === undefined) return new Response(null, { status: 202 }); // notification
  const reply = (result: unknown) => json({ jsonrpc: "2.0", id: msg.id, result });
  switch (msg.method) {
    case "initialize":
      return reply({
        protocolVersion: msg.params?.protocolVersion ?? "2025-06-18",
        capabilities: { tools: {} },
        serverInfo: { name: "rephus-mcp-test", version: "0.1.0" },
      });
    case "ping":
      return reply({});
    case "tools/list":
      return reply({ tools: TOOLS });
    case "tools/call": {
      await ensureSchema(e.DB);
      const result = await callTool(e.DB, String(msg.params?.name), msg.params?.arguments ?? {}, Date.now());
      if (result === null) return json({ jsonrpc: "2.0", id: msg.id, error: { code: -32602, message: "Unknown tool" } });
      return reply(result);
    }
    default:
      return json({ jsonrpc: "2.0", id: msg.id, error: { code: -32601, message: "Method not found" } });
  }
}

async function deviceRoutes(request: Request, e: Env, pathname: string): Promise<Response> {
  const hash = await deviceHash(request, e);
  if (!hash) return unauthorized();
  if (pathname === "/device" && request.method === "DELETE") {
    await e.DB.prepare("DELETE FROM devices WHERE hash = ?1").bind(hash).run();
    return jsonResponse({ ok: true });
  }
  if (pathname === "/status" && request.method === "GET") {
    const count = await e.DB.prepare("SELECT COUNT(*) AS n FROM tasks").first<{ n: number }>();
    return jsonResponse({ ok: true, tasks: count?.n ?? 0, syncedAt: await metaNumber(e.DB, "synced_at"), queue: await pendingQueue(e.DB, Date.now()) });
  }
  if (pathname === "/sync" && request.method === "PUT") {
    const raw = await request.text();
    if (raw.length > 400_000) return jsonResponse({ error: "too_large" }, 413);
    const tasks = parseSync((() => { try { return JSON.parse(raw); } catch { return null; } })());
    if (!tasks) return jsonResponse({ error: "bad_request" }, 400);
    const result = await applySync(e.DB, tasks, Date.now());
    return jsonResponse({ ok: true, ...result, queue: await pendingQueue(e.DB, Date.now()) });
  }
  if (pathname === "/proposals" && request.method === "GET") {
    return jsonResponse({ queue: await pendingQueue(e.DB, Date.now()) });
  }
  if (pathname === "/proposals/decide" && request.method === "POST") {
    const body = (await request.json().catch(() => null)) as { id?: unknown; status?: unknown; note?: unknown } | null;
    if (!body || typeof body.id !== "string" || typeof body.status !== "string") return jsonResponse({ error: "bad_request" }, 400);
    const ok = await decide(e.DB, body.id, body.status, typeof body.note === "string" ? body.note : "", Date.now());
    return jsonResponse({ ok });
  }
  return jsonResponse({ error: "not_found" }, 404);
}

export default {
  async fetch(request: Request, e: Env, ctx: ExecutionContext): Promise<Response> {
    const { pathname, origin } = new URL(request.url);
    const { authorizationServer, mcp } = stack(origin);
    if (pathname === "/pair/start" && request.method === "GET") return pairStart(request, e);
    if (pathname === "/pair/token" && request.method === "POST") return pairToken(request, e);
    if (["/sync", "/status", "/device", "/proposals", "/proposals/decide"].includes(pathname)) return deviceRoutes(request, e, pathname);
    if (pathname === "/authorize") return authorize(request, e);
    if (pathname === "/callback") return callback(request, e);
    if (pathname === "/mcp" || pathname.startsWith("/.well-known/oauth-protected-resource")) {
      return mcp.fetch(request, e, ctx);
    }
    if (pathname === "/") return new Response("Rephus MCP test server", { status: 200 });
    return authorizationServer.fetch(request, e, ctx);
  },
};

declare global {
  namespace Cloudflare {
    interface Env {
      OAUTH_KV: KVNamespace;
      DB: D1Database;
      ALLOWED_EMAIL: string;
      GOOGLE_CLIENT_ID: string;
      GOOGLE_CLIENT_SECRET: string;
    }
  }
}
type Env = Cloudflare.Env;
export {};
