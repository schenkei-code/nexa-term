import type { Server } from "node:http";
import { WebSocketServer, WebSocket } from "ws";
import { URL } from "node:url";
import type { IPty } from "node-pty";
import { verifyToken, type JwtPayload } from "./lib/auth.js";
import { store } from "./lib/store.js";
import { runtime } from "./lib/runtime.js";
import { logger } from "./lib/logger.js";
import { config } from "./config.js";

/**
 * Framing protocol (xterm.js compatible-ish)
 *
 *   Client → server
 *     - Binary frame: raw keystrokes (piped straight into the PTY)
 *     - Text frame with JSON:
 *         { "type": "resize", "cols": N, "rows": N }
 *         { "type": "ping" }
 *
 *   Server → client
 *     - Binary frame: raw PTY output (xterm.js .write() accepts Uint8Array)
 *     - Text frame with JSON:
 *         { "type": "exit", "code": N }
 *         { "type": "pong" }
 *         { "type": "error", "message": "..." }
 *
 * This mirrors what xterm.js's AttachAddon expects when `bidirectional: true`
 * and `inputHandler` is left default — binary both ways plus JSON control.
 */

export function attachWsServer(httpServer: Server): WebSocketServer {
  // `noServer: true` lets us hand-roll the upgrade handler so we can run auth
  // checks before the socket is upgraded. Rejecting with 401 at the HTTP layer
  // is strictly better than accepting, auth-failing, then closing.
  const wss = new WebSocketServer({ noServer: true });

  httpServer.on("upgrade", async (req, socket, head) => {
    try {
      const url = new URL(req.url ?? "/", "http://localhost");
      if (url.pathname !== "/api/session/ws") {
        socket.destroy();
        return;
      }
      const sid = url.searchParams.get("sid");
      const token = url.searchParams.get("token") ?? tokenFromCookie(req.headers["cookie"]);
      if (!sid || !token) {
        writeHttpError(socket, 400, "missing sid or token");
        return;
      }
      let payload: JwtPayload;
      try {
        payload = verifyToken(token);
      } catch {
        writeHttpError(socket, 401, "invalid token");
        return;
      }
      const rec = await store.getSession(sid);
      if (!rec || rec.userId !== payload.sub) {
        writeHttpError(socket, 404, "session not found");
        return;
      }
      wss.handleUpgrade(req, socket, head, (ws) => {
        void bridge(ws, rec.id, rec.tmuxName, payload.sub);
      });
    } catch (err) {
      logger.error({ err }, "upgrade failed");
      socket.destroy();
    }
  });

  return wss;
}

async function bridge(ws: WebSocket, sessionId: string, tmuxName: string, userId: string): Promise<void> {
  let cols = 80;
  let rows = 24;

  // We wait for the first "resize" message before spawning the PTY so the app
  // can tell us the phone's real dimensions — saves a re-render right after
  // connect. But if nothing arrives in 2s, boot with defaults.
  const firstResize = await waitForFirstResize(ws, 2_000);
  if (firstResize) {
    cols = firstResize.cols;
    rows = firstResize.rows;
  }

  let term: Awaited<ReturnType<typeof runtime.openSession>>;
  try {
    term = await runtime.openSession({ userId, tmuxName, cols, rows });
  } catch (err) {
    logger.error({ err, sessionId }, "failed to open runtime session");
    sendJson(ws, { type: "error", message: "runtime_failure" });
    ws.close(1011, "runtime failure");
    return;
  }

  await store.attachRuntimeHandle(sessionId, term.handle);
  logger.info({ sessionId, userId, handle: term.handle }, "ws attached");

  // Touch loop so idle-reaper sees us as alive.
  const touch = setInterval(() => void store.touchSession(sessionId), 30_000);

  // PTY → WebSocket.  Back-pressure: if buffered > PTY_MAX_BUFFER_BYTES we
  // pause data collection for a tick. On a phone on 3G this matters.
  term.pty.onData((data) => {
    if (ws.readyState !== ws.OPEN) return;
    if (ws.bufferedAmount > config.PTY_MAX_BUFFER_BYTES) {
      // Skip this frame; xterm.js will catch up on the next. Good enough for a terminal.
      return;
    }
    ws.send(Buffer.from(data, "utf-8"));
  });

  term.pty.onExit(({ exitCode, signal }) => {
    sendJson(ws, { type: "exit", code: exitCode, signal });
    ws.close(1000, "pty exited");
  });

  // WebSocket → PTY
  ws.on("message", (data, isBinary) => {
    try {
      if (isBinary || data instanceof Buffer) {
        term.pty.write((data as Buffer).toString("utf-8"));
        return;
      }
      const str = data.toString();
      // Text frames are JSON control messages.
      let msg: unknown;
      try {
        msg = JSON.parse(str);
      } catch {
        term.pty.write(str);
        return;
      }
      handleControlMessage(msg, ws, term.pty);
    } catch (err) {
      logger.warn({ err }, "ws message handling failed");
    }
  });

  ws.on("close", () => {
    clearInterval(touch);
    // We deliberately do NOT kill the PTY here. tmux keeps the session alive,
    // so a reconnect with the same sid re-attaches in a few ms. This is the
    // whole point of the tmux-per-user model — disconnects are free.
    logger.info({ sessionId }, "ws closed (tmux session retained)");
  });

  ws.on("error", (err) => {
    logger.warn({ err, sessionId }, "ws error");
  });
}

function handleControlMessage(msg: unknown, ws: WebSocket, term: IPty): void {
  if (typeof msg !== "object" || msg === null) return;
  const m = msg as { type?: string; cols?: number; rows?: number };
  switch (m.type) {
    case "resize":
      if (typeof m.cols === "number" && typeof m.rows === "number") {
        term.resize(m.cols, m.rows);
      }
      return;
    case "ping":
      sendJson(ws, { type: "pong", ts: Date.now() });
      return;
    default:
      return;
  }
}

function waitForFirstResize(ws: WebSocket, timeoutMs: number): Promise<{ cols: number; rows: number } | null> {
  return new Promise((resolve) => {
    const timer = setTimeout(() => {
      ws.off("message", onMessage);
      resolve(null);
    }, timeoutMs);
    const onMessage = (data: WebSocket.RawData, isBinary: boolean) => {
      if (isBinary) return;
      try {
        const parsed = JSON.parse(data.toString());
        if (parsed?.type === "resize" && typeof parsed.cols === "number" && typeof parsed.rows === "number") {
          clearTimeout(timer);
          ws.off("message", onMessage);
          resolve({ cols: parsed.cols, rows: parsed.rows });
        }
      } catch {
        /* ignore */
      }
    };
    ws.on("message", onMessage);
  });
}

function sendJson(ws: WebSocket, obj: unknown): void {
  if (ws.readyState === ws.OPEN) ws.send(JSON.stringify(obj));
}

function tokenFromCookie(header: string | string[] | undefined): string | null {
  const raw = Array.isArray(header) ? header.join(";") : header;
  if (!raw) return null;
  const match = raw.split(";").map((s) => s.trim()).find((p) => p.startsWith("mt_session="));
  return match ? decodeURIComponent(match.slice("mt_session=".length)) : null;
}

function writeHttpError(socket: import("node:stream").Duplex, status: number, reason: string): void {
  socket.write(`HTTP/1.1 ${status} ${reason}\r\nContent-Length: 0\r\n\r\n`);
  socket.destroy();
}
