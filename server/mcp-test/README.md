# Rephus server

Server for the v2 contract (`docs/features/magi.md`, section 13). The phone is the source of truth;
this is a mirror and a queue. Cloudflare Worker + D1.

- **Claude side** (MCP over Streamable HTTP at `/mcp`, Google sign-in, only `ALLOWED_EMAIL`):
  `ler_tarefas`, `mudou_desde`, `ler_diario`, `escrever_diario`, `ler_registro`.
- **App side** (device token, not the one Claude uses): `GET /pair/start`, `POST /pair/token`,
  `PUT /sync`, `GET /status`, `DELETE /device`. Only the hash of the token is stored.
- The phone sends title, first step, time, weekdays, area, state and deadline. Never notes, voice,
  obstacle or plan.

Secrets (`GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`) are set by the maintainer in the Cloudflare
dashboard, never in this repository. The Worker is built by Cloudflare from the copy
`rilclesaraiva/rephus-mcp-test`; copy these files there to deploy.

Google Cloud redirect URI: `https://rephus-mcp-test.saraivarilcle.workers.dev/callback`
(used by both the Claude sign-in and the app pairing).
MCP URL for Claude: `https://rephus-mcp-test.saraivarilcle.workers.dev/mcp`
