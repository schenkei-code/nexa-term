import { Router } from "express";
import { z } from "zod";
import crypto from "node:crypto";
import { requireAuth, type JwtPayload } from "../lib/auth.js";
import { store } from "../lib/store.js";
import { assertCanCreateSession } from "../lib/quota.js";

export const sessionsRouter: Router = Router();

sessionsRouter.use(requireAuth);

/**
 * POST /api/session/start — create (or reclaim) a tmux session name and return
 * a session id the client uses to connect over WebSocket.
 *
 * Body: { label?: string } — optional human-readable label shown in the app.
 * We do NOT spawn the PTY here; that happens on WS connect. This keeps start
 * cheap and means a lost mobile network between "start" and "attach" doesn't
 * leave an orphan PTY.
 */
sessionsRouter.post("/start", async (req, res) => {
  const { sub: userId } = (req as typeof req & { user: JwtPayload }).user;
  try {
    await assertCanCreateSession(userId);
  } catch (err) {
    const e = err as Error & { status?: number };
    return res.status(e.status ?? 500).json({ error: e.message });
  }
  const parsed = z.object({ label: z.string().max(80).optional() }).safeParse(req.body ?? {});
  const label = parsed.success ? parsed.data.label : undefined;
  // tmux names must be short & have no dots. 8 hex chars = plenty, keeps the
  // status-line readable when users run `tmux ls` themselves.
  const tmuxName = `mt_${crypto.randomBytes(4).toString("hex")}`;
  const rec = await store.createSession(userId, tmuxName);
  return res.json({
    sessionId: rec.id,
    tmuxName: rec.tmuxName,
    label: label ?? null,
    createdAt: rec.createdAt,
    wsUrl: `/api/session/ws?sid=${rec.id}`,
  });
});

/**
 * GET /api/session/list — every live session for the logged-in user.
 * Used by the mobile app's home screen.
 */
sessionsRouter.get("/list", async (req, res) => {
  const { sub: userId } = (req as typeof req & { user: JwtPayload }).user;
  const sessions = await store.listUserSessions(userId);
  return res.json({ sessions: sessions.map(summarize) });
});

/**
 * POST /api/session/resume — alias for start that requires an explicit sid and
 * confirms it still exists. Kept as a separate endpoint so app UX can branch
 * on "new" vs "resume" semantics.
 */
sessionsRouter.post("/resume", async (req, res) => {
  const { sub: userId } = (req as typeof req & { user: JwtPayload }).user;
  const parsed = z.object({ sessionId: z.string().min(1) }).safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: "bad_request" });
  const rec = await store.getSession(parsed.data.sessionId);
  if (!rec || rec.userId !== userId) return res.status(404).json({ error: "not_found" });
  await store.touchSession(rec.id);
  return res.json({
    sessionId: rec.id,
    tmuxName: rec.tmuxName,
    createdAt: rec.createdAt,
    wsUrl: `/api/session/ws?sid=${rec.id}`,
  });
});

sessionsRouter.delete("/:id", async (req, res) => {
  const { sub: userId } = (req as typeof req & { user: JwtPayload }).user;
  const id = req.params.id;
  const rec = await store.getSession(id);
  if (!rec || rec.userId !== userId) return res.status(404).json({ error: "not_found" });
  // Best-effort kill; actual tmux kill is done by ws layer since it knows the runtime.
  await store.deleteSession(id);
  return res.json({ ok: true });
});

function summarize(s: Awaited<ReturnType<typeof store.listUserSessions>>[number]) {
  return {
    id: s.id,
    tmuxName: s.tmuxName,
    createdAt: s.createdAt,
    lastSeenAt: s.lastSeenAt,
  };
}
