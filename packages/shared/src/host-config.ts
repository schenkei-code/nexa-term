// Host-Config: shared schema, used by both iOS (Swift codegen) and Android (Kotlin codegen).
// Source of truth. Do not duplicate fields in platform code — regenerate instead.

export type AuthMethod =
  | { kind: "password" }
  | { kind: "public_key"; keyId: string }
  | { kind: "agent"; agentSocket?: string };

export interface HostConfig {
  id: string;                 // UUID
  label: string;              // User-visible name
  host: string;               // IP or DNS name (supports Tailscale MagicDNS)
  port: number;               // default 22
  user: string;
  auth: AuthMethod;
  mosh: {
    enabled: boolean;
    server?: string;          // path to mosh-server, default auto
    ports?: [number, number]; // UDP port range
  };
  startup?: {
    command?: string;         // e.g. "tmux attach -t claude || tmux new -s claude"
    claudeProject?: string;   // cd + claude auto-start
  };
  theme?: string;             // theme id, falls back to global default
  tags?: string[];            // e.g. ["vps", "nox", "claude-code"]
  tailscaleNodeId?: string;   // optional Tailscale integration
  createdAt: string;          // ISO
  updatedAt: string;          // ISO
}

export interface SyncState {
  hosts: HostConfig[];
  version: number;
  deviceId: string;
  lastSyncedAt: string;
}
