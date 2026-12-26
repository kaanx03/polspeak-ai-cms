#!/bin/sh
# Builds and starts the whole system. It can be repeated: finished steps are skipped or fast.
set -eu
cd "$(dirname "$0")/.."

infra/create-env.sh
# One after the other, because each build needs much memory.
docker compose build discovery-server
docker compose build frontend
docker compose build
docker compose up -d --wait --wait-timeout 600

port=$(sed -n 's/^GATEWAY_PORT=//p' .env)
echo "PolSpeak is running: http://localhost:${port:-8080}"
echo "Sign in as teacher@polspeak.local with the DEMO_PASSWORD from .env."
