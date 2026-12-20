# Rephus MCP test server

Throwaway server for milestones 1 and 2 of the v2 contract (`docs/features/magi.md`, section 13.9).
It has one tool, `ping`, and signs people in with Google. Only `ALLOWED_EMAIL` gets a token.
It stores no tasks and no personal data: the only thing kept is the sign-in grant (KV).

Secrets (`GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`) are set by the maintainer in the Cloudflare
dashboard, never in this repository.

Google Cloud redirect URI: `https://<worker>.<subdomain>.workers.dev/callback`
MCP URL for Claude: `https://<worker>.<subdomain>.workers.dev/mcp`
