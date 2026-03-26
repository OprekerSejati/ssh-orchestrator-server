#!/usr/bin/env bash
set -euo pipefail

# Run Ktor app inside Docker Compose.
# PostgreSQL is expected to be already running outside Docker (local service, remote DB, managed DB).

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

ENV_FILE="$ROOT_DIR/.env.production"
if [[ ! -f "$ENV_FILE" ]]; then
  cp "$ROOT_DIR/.env.production.example" "$ENV_FILE"
  echo "Created $ENV_FILE from .env.production.example — set secrets and DB URL as needed."
fi

set -a
# shellcheck disable=SC1090
source "$ENV_FILE"
set +a

if [[ -z "${ORCHESTRATOR_DB_URL:-}" ]]; then
  echo "ORCHESTRATOR_DB_URL must be set in .env.production." >&2
  exit 1
fi

if [[ -z "${ORCHESTRATOR_ENCRYPTION_KEY:-}" ]]; then
  if command -v openssl >/dev/null 2>&1; then
    ORCHESTRATOR_ENCRYPTION_KEY="$(openssl rand -base64 32)"
    export ORCHESTRATOR_ENCRYPTION_KEY
    echo "Generated temporary ORCHESTRATOR_ENCRYPTION_KEY for this session."
  else
    echo "ORCHESTRATOR_ENCRYPTION_KEY is empty and openssl not found." >&2
    echo "Set ORCHESTRATOR_ENCRYPTION_KEY in .env.production (Base64 for 32 bytes)." >&2
    exit 1
  fi
fi

# Inside container, localhost points to container itself.
# If user config points to localhost DB, rewrite to host.docker.internal for Docker mode.
if [[ "$ORCHESTRATOR_DB_URL" == *"//localhost:"* ]]; then
  ORCHESTRATOR_DB_URL="${ORCHESTRATOR_DB_URL/\/\/localhost:/\/\/host.docker.internal:}"
  export ORCHESTRATOR_DB_URL
  echo "Adjusted ORCHESTRATOR_DB_URL for Docker networking: $ORCHESTRATOR_DB_URL"
fi

echo "Starting Ktor app in Docker (DB: $ORCHESTRATOR_DB_URL)..."
docker compose up --build app
