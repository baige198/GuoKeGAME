#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
STORAGE_DIR="$(cd "$ROOT_DIR/../.." && pwd)/storage"
PID_FILE="$STORAGE_DIR/netdisk-fast-download.pid"

if [[ ! -f "$PID_FILE" ]]; then
  echo "Parser PID file not found."
  exit 0
fi

PID_VALUE="$(cat "$PID_FILE" 2>/dev/null || true)"
if [[ -n "${PID_VALUE}" ]] && kill -0 "$PID_VALUE" 2>/dev/null; then
  kill "$PID_VALUE"
  echo "Parser service stopped. PID=$PID_VALUE"
else
  echo "Parser process not found. Cleaning PID file."
fi

rm -f "$PID_FILE"
