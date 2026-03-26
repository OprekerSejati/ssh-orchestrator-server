#!/usr/bin/env bash
set -euo pipefail

# Production-oriented: run the Ktor app on the host without Docker.
# Loads ONLY the repository root `.env.production` (expects PostgreSQL reachable at the URL you set there).

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

ENV_FILE="$ROOT_DIR/.env.production"
if [[ ! -f "$ENV_FILE" ]]; then
  echo "Missing: $ENV_FILE" >&2
  echo "Copy .env.production.example to .env.production and fill in production values." >&2
  exit 1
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
  echo "ORCHESTRATOR_ENCRYPTION_KEY must be set in .env.production (Base64 of exactly 32 bytes)." >&2
  exit 1
fi
if [[ -z "${ORCHESTRATOR_JWT_SECRET:-}" ]]; then
  echo "ORCHESTRATOR_JWT_SECRET must be set in .env.production." >&2
  exit 1
fi

echo "Starting Ktor (production, no Docker). DB: $ORCHESTRATOR_DB_URL"
./gradlew run
