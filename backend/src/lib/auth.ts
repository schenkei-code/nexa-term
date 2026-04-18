import crypto from "node:crypto";
import jwt from "jsonwebtoken";
import type { Request, Response, NextFunction } from "express";
import { config } from "../config.js";

export interface JwtPayload {
  sub: string; // user id
  sid?: string; // optional bound session id
}

export function signAccessToken(payload: JwtPayload): string {
  return jwt.sign(payload, config.JWT_SECRET, {
    issuer: config.JWT_ISSUER,
    expiresIn: config.JWT_TTL_SECONDS,
  });
}

export function signRefreshToken(payload: JwtPayload): string {
  return jwt.sign({ ...payload, typ: "refresh" }, config.JWT_SECRET, {
    issuer: config.JWT_ISSUER,
    expiresIn: config.REFRESH_TTL_SECONDS,
  });
}

export function verifyToken(token: string): JwtPayload {
  const decoded = jwt.verify(token, config.JWT_SECRET, {
    issuer: config.JWT_ISSUER,
  });
  if (typeof decoded === "string") throw new Error("Unexpected JWT string payload");
  return decoded as JwtPayload;
}

/**
 * Extract a token from either `Authorization: Bearer ...` (used by native apps)
 * or the `mt_session` cookie (used by the web fallback). Native apps are
 * preferred because cookies and WebKit in-app browsers don't mix well on iOS.
 */
export function extractToken(req: Request): string | null {
  const auth = req.headers["authorization"];
  if (auth && auth.startsWith("Bearer ")) return auth.slice(7);
  const raw = req.headers["cookie"];
  if (!raw) return null;
  const match = raw.split(";").map((s) => s.trim()).find((p) => p.startsWith("mt_session="));
  if (!match) return null;
  return decodeURIComponent(match.slice("mt_session=".length));
}

export function requireAuth(req: Request, res: Response, next: NextFunction): void {
  const token = extractToken(req);
  if (!token) {
    res.status(401).json({ error: "unauthorized", reason: "missing_token" });
    return;
  }
  try {
    const payload = verifyToken(token);
    (req as Request & { user: JwtPayload }).user = payload;
    next();
  } catch (err) {
    res.status(401).json({ error: "unauthorized", reason: "invalid_token" });
  }
}

/**
 * Constant-time password check. Uses scrypt because we don't want a native
 * bcrypt dep on every platform — scrypt ships with node core.
 */
export async function hashPassword(password: string): Promise<string> {
  const salt = crypto.randomBytes(16);
  const hash = (await scryptAsync(password, salt, 64)) as Buffer;
  return `scrypt$${salt.toString("hex")}$${hash.toString("hex")}`;
}

export async function verifyPassword(password: string, stored: string): Promise<boolean> {
  const [scheme, saltHex, hashHex] = stored.split("$");
  if (scheme !== "scrypt" || !saltHex || !hashHex) return false;
  const salt = Buffer.from(saltHex, "hex");
  const expected = Buffer.from(hashHex, "hex");
  const actual = (await scryptAsync(password, salt, expected.length)) as Buffer;
  return crypto.timingSafeEqual(expected, actual);
}

function scryptAsync(password: string, salt: Buffer, keylen: number): Promise<Buffer> {
  return new Promise((resolve, reject) => {
    crypto.scrypt(password, salt, keylen, (err, derived) => {
      if (err) reject(err);
      else resolve(derived as Buffer);
    });
  });
}
