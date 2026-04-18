import pty, { type IPty } from "node-pty";
import { spawnSync } from "node:child_process";
import path from "node:path";
import { config } from "../config.js";
import { logger } from "./logger.js";

/**
 * A Runtime knows how to spawn a PTY that ends up inside the user's shell
 * environment — whether that's a plain process on this host (dev) or a
 * `docker exec` into a per-user container (prod).
 *
 * Keeping this tiny makes it easy to add a Fly Machines or Nomad runtime
 * later without touching the HTTP or WS layers.
 */
export interface OpenSessionArgs {
  userId: string;
  tmuxName: string;
  cols: number;
  rows: number;
}

export interface OpenedSession {
  pty: IPty;
  /** Opaque id we persist so we can e.g. docker kill later. */
  handle: string;
}

export interface Runtime {
  openSession(args: OpenSessionArgs): Promise<OpenedSession>;
}

// ---- local runtime ---------------------------------------------------------

class LocalRuntime implements Runtime {
  async openSession({ tmuxName, cols, rows }: OpenSessionArgs): Promise<OpenedSession> {
    // tmux `-A`: attach if a session with this name exists, otherwise create.
    // That single flag is what makes our resumes free.
    const term = pty.spawn(
      config.LOCAL_TMUX_BIN,
      ["new-session", "-A", "-s", tmuxName],
      {
        name: "xterm-256color",
        cols,
        rows,
        cwd: process.env.HOME ?? "/tmp",
        env: {
          ...process.env,
          TERM: "xterm-256color",
          LANG: "en_US.UTF-8",
        },
      },
    );
    return { pty: term, handle: `local:${term.pid}` };
  }
}

// ---- docker runtime --------------------------------------------------------

class DockerRuntime implements Runtime {
  async openSession({ userId, tmuxName, cols, rows }: OpenSessionArgs): Promise<OpenedSession> {
    const containerName = this.containerFor(userId);
    this.ensureContainer(userId, containerName);

    // We run `docker exec -it <name> tmux new -A -s <tmuxName>`. node-pty
    // talks to docker's TTY end, not tmux directly.
    const term = pty.spawn(
      "docker",
      ["exec", "-it", containerName, "tmux", "new-session", "-A", "-s", tmuxName],
      {
        name: "xterm-256color",
        cols,
        rows,
        env: { ...process.env, TERM: "xterm-256color" },
      },
    );
    return { pty: term, handle: `docker:${containerName}` };
  }

  private containerFor(userId: string): string {
    // Docker container names: [a-zA-Z0-9_.-]. UUIDs have dashes, so safe.
    return `mt-user-${userId}`;
  }

  /**
   * Idempotently make sure the user's container is running. Called on every
   * session open; cheap when the container already exists (one `docker inspect`).
   */
  private ensureContainer(userId: string, name: string): void {
    const inspect = spawnSync("docker", ["inspect", "-f", "{{.State.Running}}", name], {
      encoding: "utf-8",
    });
    if (inspect.status === 0 && inspect.stdout.trim() === "true") {
      return; // already running, nothing to do
    }
    if (inspect.status === 0 && inspect.stdout.trim() === "false") {
      // Exists but stopped — start it.
      const start = spawnSync("docker", ["start", name], { encoding: "utf-8" });
      if (start.status !== 0) {
        logger.error({ name, stderr: start.stderr }, "docker start failed");
        throw new Error("runtime_start_failed");
      }
      return;
    }
    // Doesn't exist — create it with strict security flags.
    const userHome = path.join(config.DOCKER_USER_DATA_ROOT, userId);
    spawnSync("mkdir", ["-p", userHome]);
    spawnSync("chown", ["1000:1000", userHome]);

    const args = [
      "run", "-d",
      "--name", name,
      "--hostname", `mt-${userId.slice(0, 8)}`,
      "--restart", "unless-stopped",
      "--network", config.DOCKER_NETWORK,
      "--read-only",
      "--tmpfs", "/tmp:size=256m,exec",
      "--tmpfs", "/run:size=32m",
      "--cap-drop", "ALL",
      "--security-opt", "no-new-privileges",
      "--user", "1000:1000",
      "--cpus", String(config.DOCKER_CPU_LIMIT),
      "--memory", config.DOCKER_MEMORY_LIMIT,
      "--pids-limit", String(config.DOCKER_PIDS_LIMIT),
      "-v", `${userHome}:/home/user:rw`,
      config.DOCKER_IMAGE,
    ];
    const run = spawnSync("docker", args, { encoding: "utf-8" });
    if (run.status !== 0) {
      logger.error({ name, stderr: run.stderr, args }, "docker run failed");
      throw new Error("runtime_create_failed");
    }
    logger.info({ name, userId }, "user container created");
  }
}

// ---- export ---------------------------------------------------------------

export const runtime: Runtime = config.RUNTIME_MODE === "docker" ? new DockerRuntime() : new LocalRuntime();
