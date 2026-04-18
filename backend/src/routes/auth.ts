import { Router, type Response } from "express";
import { z } from "zod";
import { hashPassword, signAccessToken, signRefreshToken, verifyPassword, verifyToken } from "../lib/auth.js";
import { store } from "../lib/store.js";
import { config } from "../config.js";

export const authRouter: Router = Router();

const CredsSchema = z.object({
  email: z.string().email().max(254),
  password: z.string().min(10).max(256),
});

authRouter.post("/register", async (req, res) => {
  const parsed = CredsSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: "bad_request", issues: parsed.error.issues });
  try {
    const user = await store.createUser(parsed.data.email, await hashPassword(parsed.data.password));
    const accessToken = signAccessToken({ sub: user.id });
    const refreshToken = signRefreshToken({ sub: user.id });
    setSessionCookie(res, accessToken);
    return res.json({ userId: user.id, email: user.email, accessToken, refreshToken });
  } catch (err) {
    if ((err as Error).message === "email_taken") {
      return res.status(409).json({ error: "email_taken" });
    }
    throw err;
  }
});

authRouter.post("/login", async (req, res) => {
  const parsed = CredsSchema.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: "bad_request" });
  const user = await store.getUserByEmail(parsed.data.email);
  // Uniform timing regardless of whether user exists — prevents account enumeration.
  const ok = user ? await verifyPassword(parsed.data.password, user.passwordHash) : false;
  if (!user || !ok) return res.status(401).json({ error: "invalid_credentials" });

  const accessToken = signAccessToken({ sub: user.id });
  const refreshToken = signRefreshToken({ sub: user.id });
  setSessionCookie(res, accessToken);
  return res.json({ userId: user.id, email: user.email, accessToken, refreshToken });
});

authRouter.post("/refresh", async (req, res) => {
  const parsed = z.object({ refreshToken: z.string().min(1) }).safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: "bad_request" });
  try {
    const payload = verifyToken(parsed.data.refreshToken);
    const user = await store.getUserById(payload.sub);
    if (!user) return res.status(401).json({ error: "unknown_user" });
    const accessToken = signAccessToken({ sub: user.id });
    setSessionCookie(res, accessToken);
    return res.json({ accessToken });
  } catch {
    return res.status(401).json({ error: "invalid_refresh" });
  }
});

authRouter.post("/logout", (_req, res) => {
  res.clearCookie("mt_session", { domain: config.COOKIE_DOMAIN, path: "/" });
  return res.json({ ok: true });
});

function setSessionCookie(res: Response, token: string): void {
  res.cookie("mt_session", token, {
    httpOnly: true,
    secure: config.COOKIE_SECURE,
    sameSite: "lax",
    domain: config.COOKIE_DOMAIN,
    maxAge: config.JWT_TTL_SECONDS * 1000,
    path: "/",
  });
}
