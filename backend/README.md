# Mobile Terminal Backend

Server-side Claude Code bridge. The mobile apps (iOS, Android) never execute
code themselves — they speak HTTPS + WSS to this service, which spawns a
per-user container, opens a `tmux` session inside it, and pipes the PTY over
a WebSocket. Disconnects don't kill the session; the tmux process keeps
running and the user re-attaches on reconnect.

Why this shape: Apple App Store Guideline 2.5.2 forbids interpreters that
execute downloaded code. By doing all execution on the server, the mobile app
stays a "dumb" terminal emulator (xterm.js / SwiftTerm) — fully compliant.

## Architecture

```
 ┌───────────────────┐   HTTPS /api/auth/login           ┌──────────────────────┐
 │ iOS / Android app │ ───────────────────────────────▶  │                      │
 │ (xterm.js /       │   HTTPS /api/session/start        │  backend (Node+TS)   │
 │  SwiftTerm /      │ ◀───────────────── { sid, wsUrl } │                      │
 │  Termux-view)     │                                   │  express + ws        │
 │                   │   WSS /api/session/ws?sid&token   │                      │
 │                   │ ══════════════════════════════════▶│                     │
 └───────────────────┘      (binary PTY + JSON ctrl)     │                      │
                                                         └──┬─────────┬─────────┘
                                                            │         │
                                           node-pty spawn   │         │ docker exec
                                                            ▼         ▼
                                           ┌──────────────────────────────────────┐
                                           │  per-user container (isolated)       │
                                           │                                      │
                                           │  tmux session "mt_xxxxxxxx"          │
                                           │   ├── claude (Anthropic CLI)         │
                                           │   ├── gemini / codex / aider         │
                                           │   └── user's shell                   │
                                           │                                      │
                                           │  /home/user is a host volume so      │
                                           │  ~/.claude, ~/.ssh, project repos    │
                                           │  persist across container restarts.  │
                                           └──────────────────────────────────────┘
```

Key properties:

- **tmux-per-user** keeps sessions alive across disconnects. Users on flaky
  LTE can close the app and reattach ten minutes later with zero loss.
- **One container per user, many tmux sessions per container.** The container
  is the isolation boundary (cgroups, read-only rootfs, dropped caps); tmux
  is the persistence layer.
- **No Claude API key on the backend.** Users paste their own into the
  terminal on first run; it's stored inside the user's `/home` volume. The
  backend never sees plaintext credentials.
- **JWT auth**, issued at login, attached to both HTTP calls (Bearer) and WS
  upgrades (`?token=` query string, or HttpOnly cookie for web).

## Endpoints

| Method | Path                       | Purpose                                             |
| ------ | -------------------------- | --------------------------------------------------- |
| POST   | `/api/auth/register`       | Create account. Returns JWT access + refresh.       |
| POST   | `/api/auth/login`          | Exchange email+pw for JWTs.                         |
| POST   | `/api/auth/refresh`        | New access token from refresh token.                |
| POST   | `/api/auth/logout`         | Clear cookie. (JWTs are stateless; app drops them.) |
| POST   | `/api/session/start`       | Allocate a new tmux session name.                   |
| POST   | `/api/session/resume`      | Re-validate an existing session id.                 |
| GET    | `/api/session/list`        | All live sessions for the authed user.              |
| DELETE | `/api/session/:id`         | End a session (kills its tmux).                     |
| WS     | `/api/session/ws?sid&token`| Bidirectional PTY stream. Binary frames = raw bytes, text frames = JSON control (`resize`, `ping`). |
| GET    | `/healthz`                 | Liveness probe.                                     |

### WebSocket framing

- **Client → server**
  - Binary frame → bytes written straight to the PTY stdin.
  - Text frame (JSON) → control: `{ "type":"resize","cols":N,"rows":N }` or `{ "type":"ping" }`.
- **Server → client**
  - Binary frame → raw PTY stdout.
  - Text frame (JSON) → `{ "type":"exit","code":N,"signal":... }`, `{ "type":"pong","ts":... }`, `{ "type":"error","message":... }`.

Compatible with xterm.js's `AttachAddon` (just flip `bidirectional: true`)
and with `SwiftTerm`'s `TerminalView` when fed binary data directly.

## Runtime modes

Set `RUNTIME_MODE` in `.env`:

- `local` — `tmux new-session -A -s <name>` spawned directly on the host. Use
  for dev and for single-tenant, trusted deployments (your own VPS).
- `docker` — `docker exec <mt-user-$userId> tmux new-session -A ...`. Each
  user gets a container with a read-only rootfs, dropped capabilities,
  `--security-opt no-new-privileges`, a tmpfs for `/tmp`, and a host-mounted
  `/home/user` so their files survive container restarts.

## Quotas & limits

- `MAX_SESSIONS_PER_USER` (default 3) — caps concurrent tmux sessions.
- `SESSION_IDLE_TIMEOUT_SECONDS` (default 24h) — reaper deletes sessions whose
  last WS touch is older than this.
- `PTY_MAX_BUFFER_BYTES` (default 1 MiB) — if the WS's send buffer exceeds
  this we drop a frame rather than spiral into OOM on mobile networks.
- `express-rate-limit` — per-IP throttle on the HTTP routes.

## Local dev

```bash
cd backend
cp .env.example .env
# Edit .env — only JWT_SECRET is required. `openssl rand -hex 48` for a value.
npm install
npm run dev
# server is on http://localhost:8080
```

Quick smoke test:

```bash
curl -s localhost:8080/healthz
# → {"ok":true,"ts":...}

curl -s -X POST localhost:8080/api/auth/register \
  -H 'content-type: application/json' \
  -d '{"email":"me@example.com","password":"correcthorsebatterystaple"}'
# → { "userId":"...", "accessToken":"eyJ...", "refreshToken":"eyJ..." }

TOKEN=<accessToken from above>
curl -s -X POST localhost:8080/api/session/start \
  -H "authorization: Bearer $TOKEN"
# → { "sessionId":"...", "wsUrl":"/api/session/ws?sid=..." }
```

Connect with `wscat`:

```bash
wscat -c "ws://localhost:8080/api/session/ws?sid=<sid>&token=$TOKEN"
> {"type":"resize","cols":120,"rows":40}
# then type — bytes go to the PTY, you see tmux + bash.
```

## Production deploy

Two supported shapes:

- **Hostinger VPS** — see [`../docs/deployment-hostinger.md`](../docs/deployment-hostinger.md).
  Uses docker-compose, nginx for TLS termination, per-user containers on the
  same host. Low cost, simple to reason about, caps out around ~50 concurrent
  heavy users per 4 vCPU / 8 GB box.
- **Fly.io** — `fly deploy` with the included `fly.toml`. For multi-tenant at
  scale, swap the `docker` runtime for a Fly Machines runtime that spawns one
  Machine per user (not included; scaffold with `DOCKER_*` as the template).

## Security notes

- TLS is terminated upstream (nginx on Hostinger, Fly proxy on Fly.io). The
  Node process binds plain HTTP on `PORT`.
- JWT secret must be ≥32 chars; rotate by adding a `JWT_SECRET_NEXT` and
  bumping after clients refresh (left as follow-up).
- Passwords hashed with scrypt (no native bcrypt dep). 64-byte key, 16-byte
  salt, per-entry.
- User containers are `--read-only` + `--cap-drop ALL` + non-root. The only
  writable paths are the mounted `/home/user` volume and tmpfs `/tmp`.
- Rate limit is per-IP by default. Behind nginx/Fly we trust `X-Forwarded-For`
  (`app.set("trust proxy", 1)`).
- The backend never sees a user's Anthropic API key. Users paste it directly
  into `claude` inside their container; it lives in their `/home` volume.

## Directory layout

```
backend/
  src/
    config.ts          # zod-validated env config
    server.ts          # entry point
    ws.ts              # PTY ↔ WebSocket bridge
    lib/
      auth.ts          # JWT + scrypt + middleware
      logger.ts        # pino
      store.ts         # in-memory store (swap to sqlite/redis)
      runtime.ts       # local | docker PTY spawner
      quota.ts         # per-user session caps + idle reaper
    routes/
      auth.ts
      sessions.ts
  Dockerfile           # the backend image
  Dockerfile.shell     # the per-user shell image
  docker-compose.yml   # single-host deploy on Hostinger
  fly.toml             # Fly.io deploy
  .env.example
```
