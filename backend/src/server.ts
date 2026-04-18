/**
 * Mobile Terminal — backend bridge server.
 *
 *   iOS / Android terminal app
 *         │  (HTTPS + WSS, JWT)
 *         ▼
 *   ┌──────────────┐   docker exec   ┌──────────────────────────┐
 *   │  this server │ ───────────────▶│  per-user container      │
 *   │  (Node+TS)   │                 │  tmux ← claude, gemini…  │
 *   └──────────────┘                 └──────────────────────────┘
 *
 * The server does three jobs:
 *   1.  Auth (register / login / JWT refresh).
 *   2.  Session bookkeeping — map { userId → tmux session names }.
 *   3.  Bridge: upgrade a WSS request into a PTY that runs `tmux new -A -s <name>`
 *       inside the user's container. Disconnects don't kill the tmux session,
 *       so mobile-network hiccups are invisible.
 *
 * Code execution never happens on the device — this is what keeps the iOS app
 * inside Apple Guideline 2.5.2 ("no executable code downloaded to the app").
 */

import http from "node:http";
import express from "express";
import cors from "cors";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import pinoHttp from "pino-http";
import { config } from "./config.js";
import { logger } from "./lib/logger.js";
import { authRouter } from "./routes/auth.js";
import { sessionsRouter } from "./routes/sessions.js";
import { attachWsServer } from "./ws.js";

const app = express();

app.disable("x-powered-by");
app.set("trust proxy", 1); // we expect to run behind nginx/fly proxy

app.use(helmet({ contentSecurityPolicy: false })); // CSP is for the browser UI, not the API
app.use(
  cors({
    origin: config.CORS_ORIGINS.length > 0 ? config.CORS_ORIGINS : false,
    credentials: true,
    methods: ["GET", "POST", "DELETE", "OPTIONS"],
  }),
);
app.use(express.json({ limit: "64kb" }));
app.use(pinoHttp({ logger }));

// Global rate limit — per-IP. WS upgrades skip this because the important
// choke point there is the per-user session quota enforced by sessionsRouter.
app.use(
  rateLimit({
    windowMs: config.RATE_LIMIT_WINDOW_MS,
    max: config.RATE_LIMIT_MAX,
    standardHeaders: true,
    legacyHeaders: false,
    skip: (req) => req.method === "OPTIONS",
  }),
);

app.get("/healthz", (_req, res) => res.json({ ok: true, ts: Date.now() }));

app.use("/api/auth", authRouter);
app.use("/api/session", sessionsRouter);

app.use((err: unknown, _req: express.Request, res: express.Response, _next: express.NextFunction) => {
  logger.error({ err }, "unhandled error");
  res.status(500).json({ error: "internal_error" });
});

const server = http.createServer(app);
attachWsServer(server);

server.listen(config.PORT, config.HOST, () => {
  logger.info(
    {
      host: config.HOST,
      port: config.PORT,
      runtime: config.RUNTIME_MODE,
      store: config.STORE_DRIVER,
    },
    "mobile-terminal backend listening",
  );
});

// Graceful shutdown — important inside Docker/Fly so SIGTERM doesn't leave
// orphan PTYs on the host.
for (const sig of ["SIGINT", "SIGTERM"] as const) {
  process.on(sig, () => {
    logger.info({ sig }, "shutting down");
    server.close(() => process.exit(0));
    setTimeout(() => process.exit(1), 10_000).unref();
  });
}
