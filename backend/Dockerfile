# syntax=docker/dockerfile:1.7
# ---- build stage ----
FROM node:20-bookworm-slim AS build
WORKDIR /app

# node-pty needs a C++ toolchain + python during `npm ci`, none of which we
# want in the runtime image.
RUN apt-get update \
 && apt-get install -y --no-install-recommends python3 make g++ \
 && rm -rf /var/lib/apt/lists/*

COPY package.json ./
RUN npm install --omit=optional --no-audit --no-fund

COPY tsconfig.json ./
COPY src ./src
RUN npm run build

# Prune dev deps for the final copy-over.
RUN npm prune --omit=dev

# ---- runtime stage ----
FROM node:20-bookworm-slim AS runtime
WORKDIR /app

# tmux is only needed if RUNTIME_MODE=local. docker CLI is needed if
# RUNTIME_MODE=docker (we shell out to `docker exec`). Install both so a
# single image works in either mode; turn off anything unused via env.
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      tmux \
      ca-certificates \
      tini \
      docker.io \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --gid 1000 app \
 && useradd  --uid 1000 --gid 1000 --create-home app

COPY --from=build /app/node_modules ./node_modules
COPY --from=build /app/dist ./dist
COPY --from=build /app/package.json ./

ENV NODE_ENV=production
EXPOSE 8080

USER app
ENTRYPOINT ["/usr/bin/tini", "--"]
CMD ["node", "dist/server.js"]
