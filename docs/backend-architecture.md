# Backend Architecture

This document is the deep dive; the [backend README](../backend/README.md) is
the quick-start. Read both together.

## Goals

1. **App-Store-safe:** no code execution in the mobile app — Apple Guideline
   2.5.2 and Google's equivalent are satisfied by design because the app only
   renders a terminal and shuttles bytes.
2. **Native-feeling latency:** keystroke → character-on-screen must feel
   identical to `ssh` to the same VPS. We target <100 ms round-trip on LTE.
3. **Zero-loss reconnects:** airplane mode, subway, battery saver kicking in
   — none of these should lose work. tmux solves this.
4. **Multi-tenant safe:** one bad user's `rm -rf /` must not touch anyone
   else. Container isolation + read-only rootfs + dropped caps + per-user
   volume.
5. **Low operational cost:** a Hostinger KVM2 (€7/mo, 2 vCPU, 8 GB) should
   happily run 10–20 concurrent users.

## Request lifecycle

### 1. Auth

```
POST /api/auth/login { email, password }
  → 200 { accessToken, refreshToken, userId, email }
     Set-Cookie: mt_session=<access> HttpOnly Secure SameSite=Lax
```

The mobile app persists both tokens in Keychain / EncryptedSharedPreferences.
The cookie is set for the benefit of the web fallback (xterm.js in a browser
for desktop use). On WS upgrade the server accepts either `?token=` or the
cookie; native apps always use the query string because `WKWebView` and
`ATS`-blocked WebSockets interact badly with cookies on some carriers.

### 2. Session allocation

```
POST /api/session/start
  Authorization: Bearer <access>
  → 200 { sessionId, tmuxName, createdAt, wsUrl }
```

Only metadata at this point — we don't spawn the PTY here. Reasons:

- Mobile networks drop between `start` and the WS upgrade often enough that
  eagerly spawning would leak PTYs.
- We can cheaply enforce `MAX_SESSIONS_PER_USER` without touching the
  runtime.
- `start` is idempotent-ish: clients may call it again if they lose the `sid`
  in memory, and each call just reserves another slot up to the quota.

### 3. WebSocket upgrade & PTY bring-up

```
GET /api/session/ws?sid=…&token=… HTTP/1.1
Upgrade: websocket
```

The upgrade handler:

1. Verifies the JWT.
2. Looks up the session record, confirms owner.
3. Handshakes the WS.
4. Waits up to 2 s for the first `{ "type":"resize", cols, rows }` from the
   client so we can create the PTY at the phone's exact dimensions (avoids a
   visible reflow on connect).
5. Calls `runtime.openSession({ userId, tmuxName, cols, rows })` which either
   - (local mode) `pty.spawn("tmux", ["new-session","-A","-s",tmuxName])`, or
   - (docker mode) ensures `mt-user-<userId>` container exists (creates with
     strict security flags if not), then
     `pty.spawn("docker",["exec","-it",name,"tmux","new-session","-A","-s",tmuxName])`.

   The `-A` flag means "attach if exists, else create" — this is how resumes
   work. The same `tmuxName` always attaches to the same running tmux.

6. Pipes PTY stdout → WS (binary) and WS → PTY stdin (binary); translates
   text JSON control frames (`resize`, `ping`) into `term.resize(...)` calls
   or `pong` replies.

### 4. Disconnect & resume

When the WS closes (app backgrounded, tunnel reset, anything) we **do not**
kill the PTY's process. tmux keeps running inside the container. The PTY we
spawned dies when `docker exec` notices the SSH-like channel is gone, but
that's fine — we spawn a new `docker exec` on next connect and `-A` reattaches
to the same tmux. User sees exactly where they left off, down to the cursor
position.

### 5. Session end

```
DELETE /api/session/:id
```

Removes the metadata row. The next time a WS connects for that sid it will
404; the tmux session is killed lazily by the runtime layer on cleanup.

## State we keep (and don't)

- **Keep:** users (id, email, pw hash), sessions (id, owner, tmuxName,
  runtime handle, timestamps).
- **Don't keep:** scrollback, terminal output, commands run. Privacy by
  default. If we ever add session recording it's opt-in per-session.

Storage driver is pluggable. MVP uses an in-memory map (process restart =
logout for everyone); production uses SQLite (single file, `litestream` to
S3 if you want disaster recovery) or Redis.

## Runtime: why Docker and not Kubernetes

Kubernetes is the obvious answer for "multi-tenant sandboxes" at scale. For
the MVP it's overkill: it adds an order of magnitude of ops burden, and on a
single VPS we're paying for etcd + kubelet + network plugins to solve
problems that `docker run --read-only --cap-drop ALL …` already solves.

When we grow past ~200 concurrent users on a single host, we swap the
`DockerRuntime` implementation for either:

- **Fly Machines runtime** — one Machine per user, Fly Proxy in front;
  autoscales to zero when idle.
- **Nomad runtime** — same API surface, Nomad schedules containers across a
  fleet.
- **k3s runtime** — if we're already running k8s for other things.

The `Runtime` interface is tiny on purpose so these swaps are localized to
one file.

## Security model

| Layer                 | Mitigation                                                       |
| --------------------- | ---------------------------------------------------------------- |
| Transport             | TLS terminated upstream (nginx / Fly proxy); HSTS on the LB.     |
| Auth                  | JWT signed HS256 with 48-byte secret; short access TTL, longer refresh. |
| Password storage      | scrypt (N=16384 default), 16-byte salt, 64-byte key per entry.   |
| Account enumeration   | Uniform response for "unknown email" vs "wrong password".        |
| Session hijack        | `mt_session` cookie is HttpOnly + Secure + SameSite=Lax.         |
| CSRF                  | API requires `Authorization: Bearer` OR same-origin cookie + custom header; browser-only routes set `SameSite=Lax`. |
| Rate limit            | `express-rate-limit`, per-IP, 120 req / 60 s default.            |
| Per-user quota        | `MAX_SESSIONS_PER_USER`; expired sessions reaped on next `start`. |
| Container breakout    | `--read-only`, `--cap-drop ALL`, `--security-opt no-new-privileges`, non-root UID, `--pids-limit`, `--memory`, `--cpus`. |
| Network egress        | User containers join a dedicated network; apply host firewall if you need to block e.g. SMTP. |
| Secret sprawl         | Backend never handles user's Anthropic API key; it lives inside the user's container volume. |
| Log hygiene           | pino redaction on `authorization`, `cookie`, `password`, `token`. |

Explicit non-goals:

- We do **not** prevent a user from `curl`ing from inside their own
  container. They brought the CLI, they can use the network.
- We do **not** sandbox `claude` or other tools inside the container beyond
  the container itself. The container *is* the sandbox.

## Observability

- `/healthz` for load-balancer probes.
- Structured pino logs; ship with `pino-http` in each request.
- For production: add Prometheus metrics (`prom-client`) — `active_sessions`,
  `ws_bytes_in/out`, `pty_spawn_errors`, `container_create_duration_seconds`.
  Not in MVP.

## Testing approach

- Unit: `lib/auth.ts` (JWT roundtrip + scrypt verify), `lib/quota.ts` (eviction).
- Integration: spin up the server against the in-memory store, hit
  `/api/auth/register` → `/api/session/start` → WS, send `"echo hi\n"`,
  assert we receive `hi`.
- Load: `artillery` script that opens N WS + types steadily; watch memory +
  CPU. Target: 100 concurrent idle sessions per GB of RAM.

## Future work (not in MVP)

- [ ] SQLite + Redis store implementations behind the `Store` interface.
- [ ] Refresh-token rotation + revocation list.
- [ ] OAuth (GitHub / Apple / Google sign-in).
- [ ] Session recording (opt-in, asciinema format).
- [ ] Fly Machines runtime.
- [ ] Per-user outbound firewall rules (nftables egress policy).
- [ ] Rotating JWT secret with overlap window.
- [ ] Prometheus metrics + Grafana dashboard.
