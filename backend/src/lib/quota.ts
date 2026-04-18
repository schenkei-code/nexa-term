import { config } from "../config.js";
import { store } from "./store.js";

/**
 * Enforce per-user session caps. Called from /api/session/start.
 * We also reap sessions idle for more than SESSION_IDLE_TIMEOUT_SECONDS so a
 * forgotten tab doesn't block the user's quota forever.
 */
export async function assertCanCreateSession(userId: string): Promise<void> {
  const now = Date.now();
  const cutoff = now - config.SESSION_IDLE_TIMEOUT_SECONDS * 1000;
  const sessions = await store.listUserSessions(userId);
  for (const s of sessions) {
    if (s.lastSeenAt < cutoff) {
      await store.deleteSession(s.id);
    }
  }
  const live = (await store.listUserSessions(userId)).length;
  if (live >= config.MAX_SESSIONS_PER_USER) {
    const err = new Error("session_quota_exceeded");
    (err as Error & { status?: number }).status = 429;
    throw err;
  }
}
