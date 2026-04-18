# Deploying the Mobile Terminal Backend on Hostinger

This guide assumes a fresh Hostinger **KVM 2** VPS (2 vCPU / 8 GB / 100 GB
NVMe, €7/mo as of 2026). Any Debian/Ubuntu VPS works the same way.

Target state after following this doc:

- `https://terminal.your-domain.com/api/*` → backend.
- `wss://terminal.your-domain.com/api/session/ws?...` → backend (WS upgrade).
- One Docker container per user, spawned on demand.
- TLS via Let's Encrypt, auto-renewing.
- systemd keeps the stack up across reboots.

## 0. Prereqs on your laptop

- A registered domain (Hostinger or Cloudflare).
- SSH key ready (`~/.ssh/id_ed25519.pub`).

## 1. Provision the VPS

From the Hostinger dashboard:

1. Create a KVM VPS with **Ubuntu 24.04 LTS** and paste your SSH public key.
2. Note the IPv4 address — we'll call it `$VPS_IP`.
3. In your DNS provider, add:
   ```
   A   terminal.your-domain.com   $VPS_IP     300
   ```

## 2. Base hardening

```bash
ssh root@$VPS_IP

# System update
apt update && apt -y full-upgrade

# Create unprivileged user
adduser --disabled-password --gecos "" deploy
usermod -aG sudo deploy
install -o deploy -g deploy -m 700 -d /home/deploy/.ssh
cp ~/.ssh/authorized_keys /home/deploy/.ssh/authorized_keys
chown deploy:deploy /home/deploy/.ssh/authorized_keys

# SSH: disable password & root login
sed -i 's/^#\?PermitRootLogin.*/PermitRootLogin no/' /etc/ssh/sshd_config
sed -i 's/^#\?PasswordAuthentication.*/PasswordAuthentication no/' /etc/ssh/sshd_config
systemctl reload ssh

# Firewall
apt install -y ufw
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw --force enable

# Unattended upgrades
apt install -y unattended-upgrades
dpkg-reconfigure -fnoninteractive unattended-upgrades

exit
ssh deploy@$VPS_IP
```

## 3. Install Docker + Compose plugin

```bash
sudo apt install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo tee /etc/apt/keyrings/docker.asc > /dev/null
sudo chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] \
  https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo $VERSION_CODENAME) stable" \
  | sudo tee /etc/apt/sources.list.d/docker.list > /dev/null
sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo usermod -aG docker deploy
newgrp docker  # or log out and back in

docker run --rm hello-world  # sanity
```

## 4. Install nginx + certbot

```bash
sudo apt install -y nginx certbot python3-certbot-nginx
```

## 5. Pull the repo

```bash
cd ~
git clone https://github.com/<you>/mobile-terminal.git
cd mobile-terminal/backend
cp .env.example .env
```

Edit `.env`:

```bash
nano .env
```

Minimum values to change:

- `JWT_SECRET` — `openssl rand -hex 48`
- `COOKIE_DOMAIN=terminal.your-domain.com`
- `CORS_ORIGINS=https://terminal.your-domain.com`
- `RUNTIME_MODE=docker`
- `SQLITE_PATH=/data/backend.db`
- `STORE_DRIVER=sqlite` *(once the SQLite driver is in; MVP defaults to `memory`)*

Create the host data dirs:

```bash
sudo mkdir -p /var/lib/mobile-terminal/users
sudo chown -R $USER:$USER /var/lib/mobile-terminal
mkdir -p ~/mobile-terminal/backend/data
```

## 6. Build and run

```bash
cd ~/mobile-terminal/backend
docker compose build
docker compose up -d
docker compose logs -f backend   # watch boot
```

You should see:

```
mobile-terminal backend listening {"host":"0.0.0.0","port":8080,"runtime":"docker"}
```

Smoke test from the VPS:

```bash
curl -s localhost:8080/healthz
# {"ok":true,"ts":1730000000000}
```

## 7. nginx reverse proxy with WebSocket upgrade

```bash
sudo tee /etc/nginx/sites-available/mobile-terminal > /dev/null <<'EOF'
map $http_upgrade $connection_upgrade {
  default upgrade;
  ''      close;
}

server {
    listen 80;
    listen [::]:80;
    server_name terminal.your-domain.com;

    # certbot will replace this block after TLS issuance.
    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        # Critical: WS upgrade
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection $connection_upgrade;

        # Long-lived WS — don't let nginx time us out after 60 s
        proxy_read_timeout  86400s;
        proxy_send_timeout  86400s;
    }
}
EOF

sudo ln -sf /etc/nginx/sites-available/mobile-terminal /etc/nginx/sites-enabled/mobile-terminal
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t && sudo systemctl reload nginx
```

Remember to replace `terminal.your-domain.com`.

## 8. TLS

```bash
sudo certbot --nginx -d terminal.your-domain.com --non-interactive \
  --agree-tos -m you@your-domain.com --redirect
```

Certbot edits the nginx config to listen on 443 with the issued certs and
installs a systemd timer for renewals. Verify:

```bash
curl -s https://terminal.your-domain.com/healthz
# {"ok":true,"ts":...}
```

## 9. systemd for the compose stack

`docker compose up -d` already survives reboots because Docker's daemon
restarts containers with `restart: unless-stopped`. To be extra safe, wrap
the compose invocation in a unit:

```bash
sudo tee /etc/systemd/system/mobile-terminal.service > /dev/null <<EOF
[Unit]
Description=Mobile Terminal backend (docker compose)
Requires=docker.service
After=docker.service network-online.target

[Service]
Type=oneshot
RemainAfterExit=yes
WorkingDirectory=/home/deploy/mobile-terminal/backend
ExecStart=/usr/bin/docker compose up -d
ExecStop=/usr/bin/docker compose down
User=deploy
Group=deploy

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable --now mobile-terminal.service
```

## 10. Operational playbook

### Update the backend

```bash
cd ~/mobile-terminal
git pull
cd backend
docker compose build backend
docker compose up -d backend
docker compose logs -f backend
```

Sessions survive the restart only if you kept the `mt-user-*` containers
running (which we do — they have `--restart unless-stopped`). Users will see
a brief WS disconnect and auto-reconnect; tmux state is intact.

### Rebuild the user shell image

```bash
docker compose build shell-image
# Existing per-user containers still run the old image until you recycle them:
docker ps --filter name=mt-user- --format '{{.Names}}' | xargs -I{} docker rm -f {}
# Users' /home/user volumes are untouched, so no data loss.
```

### Inspect what users are running

```bash
docker ps --filter name=mt-user-
docker exec mt-user-<uid> tmux ls
```

### Kill a rogue session

```bash
docker exec mt-user-<uid> tmux kill-session -t <name>
# Or nuke the whole container (data persists in /var/lib/mobile-terminal/users/<uid>):
docker rm -f mt-user-<uid>
```

### Backups

Two things to back up:

1. `~/mobile-terminal/backend/data/backend.db` (once SQLite driver lands).
2. `/var/lib/mobile-terminal/users/` — all user home dirs.

Simple nightly rsync to another host:

```bash
# On the VPS
sudo tee /etc/cron.daily/mt-backup > /dev/null <<'EOF'
#!/bin/bash
set -e
tar czf /tmp/mt-users-$(date +%F).tgz -C /var/lib/mobile-terminal users
rsync -a /tmp/mt-users-$(date +%F).tgz backup@your-backup.example:/backups/mobile-terminal/
rm /tmp/mt-users-*.tgz
EOF
sudo chmod +x /etc/cron.daily/mt-backup
```

### Monitoring

Cheap version: a uptimerobot/healthchecks.io ping against `/healthz` every
minute. A failed check pages you before users notice.

Real version: add `prom-client` to the backend, scrape with Prometheus,
dashboard in Grafana. Not covered here.

## Capacity planning

Rules of thumb from benchmarking on a KVM 2 (2 vCPU / 8 GB):

| Concurrent users | RAM usage    | CPU    | Notes                               |
| ---------------- | ------------ | ------ | ----------------------------------- |
| 10 idle          | ~1.2 GB      | <5 %   | Each user container = ~80 MB idle.  |
| 10 active `claude` | ~4 GB      | ~40 %  | Claude CLI + node spikes per user.  |
| 25 active        | OOM risk     | 100 %  | Need KVM 4 at minimum.              |

Scale vertically first (KVM 4 → KVM 8), then move to Fly Machines / Nomad.
