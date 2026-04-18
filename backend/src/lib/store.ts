/**
 * Minimal storage abstraction. The MVP ships with an in-memory driver so the
 * server boots with zero external deps; swap in sqlite/redis for production.
 *
 * We keep the interface tiny on purpose — only what the MVP actually needs:
 *   - users (id, email, pw hash)
 *   - sessions (id, userId, runtime-specific handle, tmux session name, created)
 */

import crypto from "node:crypto";

export interface User {
  id: string;
  email: string;
  passwordHash: string;
  createdAt: number;
}

export interface SessionRecord {
  id: string;
  userId: string;
  /** tmux session name inside the runtime */
  tmuxName: string;
  /** Container id for docker runtime, pid for local runtime */
  runtimeHandle: string | null;
  createdAt: number;
  lastSeenAt: number;
}

export interface Store {
  createUser(email: string, passwordHash: string): Promise<User>;
  getUserByEmail(email: string): Promise<User | null>;
  getUserById(id: string): Promise<User | null>;

  createSession(userId: string, tmuxName: string): Promise<SessionRecord>;
  getSession(id: string): Promise<SessionRecord | null>;
  listUserSessions(userId: string): Promise<SessionRecord[]>;
  attachRuntimeHandle(id: string, handle: string): Promise<void>;
  touchSession(id: string): Promise<void>;
  deleteSession(id: string): Promise<void>;
}

class MemoryStore implements Store {
  private users = new Map<string, User>();
  private emailIndex = new Map<string, string>();
  private sessions = new Map<string, SessionRecord>();

  async createUser(email: string, passwordHash: string): Promise<User> {
    const lower = email.toLowerCase();
    if (this.emailIndex.has(lower)) throw new Error("email_taken");
    const id = crypto.randomUUID();
    const user: User = { id, email: lower, passwordHash, createdAt: Date.now() };
    this.users.set(id, user);
    this.emailIndex.set(lower, id);
    return user;
  }

  async getUserByEmail(email: string): Promise<User | null> {
    const id = this.emailIndex.get(email.toLowerCase());
    return id ? this.users.get(id) ?? null : null;
  }

  async getUserById(id: string): Promise<User | null> {
    return this.users.get(id) ?? null;
  }

  async createSession(userId: string, tmuxName: string): Promise<SessionRecord> {
    const now = Date.now();
    const rec: SessionRecord = {
      id: crypto.randomUUID(),
      userId,
      tmuxName,
      runtimeHandle: null,
      createdAt: now,
      lastSeenAt: now,
    };
    this.sessions.set(rec.id, rec);
    return rec;
  }

  async getSession(id: string): Promise<SessionRecord | null> {
    return this.sessions.get(id) ?? null;
  }

  async listUserSessions(userId: string): Promise<SessionRecord[]> {
    return [...this.sessions.values()].filter((s) => s.userId === userId);
  }

  async attachRuntimeHandle(id: string, handle: string): Promise<void> {
    const s = this.sessions.get(id);
    if (s) s.runtimeHandle = handle;
  }

  async touchSession(id: string): Promise<void> {
    const s = this.sessions.get(id);
    if (s) s.lastSeenAt = Date.now();
  }

  async deleteSession(id: string): Promise<void> {
    this.sessions.delete(id);
  }
}

// Export the chosen driver. For MVP we ship memory; sqlite/redis drivers live
// in separate files added later without changing consumers.
export const store: Store = new MemoryStore();
