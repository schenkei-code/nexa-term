import "dotenv/config";
import { z } from "zod";

/**
 * Centralised, validated configuration. Throws on startup if anything is
 * missing or malformed — we want to fail loud, not discover at runtime that
 * JWT_SECRET is `undefined`.
 */
const Schema = z.object({
  PORT: z.coerce.number().int().positive().default(8080),
  HOST: z.string().default("0.0.0.0"),

  JWT_SECRET: z.string().min(32, "JWT_SECRET must be >= 32 chars"),
  JWT_ISSUER: z.string().default("mobile-terminal"),
  JWT_TTL_SECONDS: z.coerce.number().int().positive().default(3600),
  REFRESH_TTL_SECONDS: z.coerce.number().int().positive().default(60 * 60 * 24 * 30),

  COOKIE_SECURE: z.coerce.boolean().default(true),
  COOKIE_DOMAIN: z.string().optional(),

  CORS_ORIGINS: z
    .string()
    .default("")
    .transform((v) => v.split(",").map((s) => s.trim()).filter(Boolean)),

  MAX_SESSIONS_PER_USER: z.coerce.number().int().positive().default(3),
  SESSION_IDLE_TIMEOUT_SECONDS: z.coerce.number().int().positive().default(86400),
  PTY_MAX_BUFFER_BYTES: z.coerce.number().int().positive().default(1024 * 1024),

  RATE_LIMIT_WINDOW_MS: z.coerce.number().int().positive().default(60_000),
  RATE_LIMIT_MAX: z.coerce.number().int().positive().default(120),

  STORE_DRIVER: z.enum(["memory", "sqlite", "redis"]).default("memory"),
  SQLITE_PATH: z.string().default("./data/backend.db"),
  REDIS_URL: z.string().default("redis://localhost:6379"),

  RUNTIME_MODE: z.enum(["local", "docker"]).default("local"),

  DOCKER_IMAGE: z.string().default("ghcr.io/schenkei/mobile-terminal-shell:latest"),
  DOCKER_NETWORK: z.string().default("mt-user-net"),
  DOCKER_CPU_LIMIT: z.coerce.number().positive().default(1.0),
  DOCKER_MEMORY_LIMIT: z.string().default("1g"),
  DOCKER_PIDS_LIMIT: z.coerce.number().int().positive().default(512),
  DOCKER_USER_DATA_ROOT: z.string().default("/var/lib/mobile-terminal/users"),

  LOCAL_SHELL: z.string().default("/bin/bash"),
  LOCAL_TMUX_BIN: z.string().default("/usr/bin/tmux"),
});

export type Config = z.infer<typeof Schema>;

function loadConfig(): Config {
  const parsed = Schema.safeParse(process.env);
  if (!parsed.success) {
    // Print a human-readable report and exit. In dev this is the most common
    // first-run mistake, so err on the side of friendliness.
    const issues = parsed.error.issues
      .map((i) => `  - ${i.path.join(".")}: ${i.message}`)
      .join("\n");
    console.error("Invalid backend configuration:\n" + issues);
    process.exit(1);
  }
  return parsed.data;
}

export const config = loadConfig();
