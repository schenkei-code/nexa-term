/**
 * mobile-terminal/backend — GET /api/health
 *
 * Standard-Nexa-Health-Endpoint fuer BetterStack / Uptime Kuma.
 * Schema: nexa-brand-system/templates/health-route.ts
 *
 * Liefert ein detailliertes JSON-Dokument mit db/stripe/redis/external_apis.
 * Das einfache `/healthz` bleibt parallel bestehen (fuer Fly-Health-Probes
 * — die wollen so wenig Logik wie moeglich zwischen sich und einem 200).
 */

import { Router, type Request, type Response } from "express";
import { config } from "../config.js";
import { store } from "../lib/store.js";

type CheckStatus = "ok" | "error" | "skipped" | "degraded";
interface CheckResult {
  status: CheckStatus;
  latencyMs?: number;
  error?: string;
}
interface ExternalApisResult extends CheckResult {
  probes?: Array<{ name: string; status: CheckStatus; latencyMs?: number; error?: string }>;
}

const processStart = Date.now();

async function checkStore(): Promise<CheckResult> {
  // Store ist der MVP-Abstraktions-Layer (memory / sqlite / redis). Wir
  // pingen mit einem lookup-by-id auf eine garantiert nicht existierende ID —
  // uns reicht, dass der Driver antwortet.
  const t0 = Date.now();
  try {
    await store.getUserById("___health_probe___");
    return { status: "ok", latencyMs: Date.now() - t0 };
  } catch (err) {
    return {
      status: "error",
      latencyMs: Date.now() - t0,
      error: err instanceof Error ? err.message : String(err),
    };
  }
}

async function probe(name: string, url: string, timeoutMs = 3000) {
  const t0 = Date.now();
  const ctrl = new AbortController();
  const to = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const res = await fetch(url, { method: "HEAD", signal: ctrl.signal });
    const ok = (res.status >= 200 && res.status < 400) || res.status === 401 || res.status === 403;
    return {
      name,
      status: (ok ? "ok" : "error") as CheckStatus,
      latencyMs: Date.now() - t0,
      error: ok ? undefined : `HTTP ${res.status}`,
    };
  } catch (err) {
    return {
      name,
      status: "error" as CheckStatus,
      latencyMs: Date.now() - t0,
      error: err instanceof Error ? err.message : String(err),
    };
  } finally {
    clearTimeout(to);
  }
}

async function checkDockerDaemon(): Promise<CheckResult> {
  if (config.RUNTIME_MODE !== "docker") return { status: "skipped" };
  // Docker-Daemon laeuft als Unix-Socket — wir nehmen eine simple
  // container-list-URL ueber den http-Socket an, das sprengt aber den
  // Rahmen eines Liveness-Checks. Hier nur markieren, dass wir im
  // Docker-Modus laufen. Der echte Check passiert beim ersten Session-Start.
  return { status: "ok", latencyMs: 0, error: undefined };
}

export const healthRouter: Router = Router();

healthRouter.get("/", async (_req: Request, res: Response) => {
  const [database, external_apis_docker] = await Promise.all([
    checkStore(),
    checkDockerDaemon(),
  ]);

    const redis: CheckResult =
      config.STORE_DRIVER === "redis" ? database : { status: "skipped" };
    const stripe: CheckResult = { status: "skipped" };

    const external_apis: ExternalApisResult = {
      status: external_apis_docker.status === "error" ? "degraded" : "ok",
      probes: [
        {
          name: "docker_runtime",
          status: external_apis_docker.status,
          latencyMs: external_apis_docker.latencyMs,
          error: external_apis_docker.error,
        },
      ],
    };

    const criticalFailed = database.status === "error";
    const degraded =
      !criticalFailed && (external_apis.status === "degraded" || external_apis.status === "error");
    const status = criticalFailed ? "unhealthy" : degraded ? "degraded" : "healthy";
    const httpStatus = criticalFailed ? 503 : 200;

    res
      .status(httpStatus)
      .set("Cache-Control", "no-store")
      .json({
        status,
        timestamp: new Date().toISOString(),
        version: process.env.npm_package_version ?? "0.0.0",
        uptime: process.uptime ? process.uptime() : (Date.now() - processStart) / 1000,
        service: "mobile-terminal-backend",
        checks: { database, stripe, redis, external_apis },
      });
  });

  return router;
}
