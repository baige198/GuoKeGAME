#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PACKAGE_DIR="$ROOT_DIR/web-service/target/package"
JAR_PATH="$PACKAGE_DIR/netdisk-fast-download.jar"
STORAGE_DIR="$(cd "$ROOT_DIR/../.." && pwd)/storage"
PID_FILE="$STORAGE_DIR/netdisk-fast-download.pid"
STDOUT_FILE="$STORAGE_DIR/netdisk-fast-download.stdout.log"
STDERR_FILE="$STORAGE_DIR/netdisk-fast-download.stderr.log"
JAVA_BIN="${JAVA_HOME:-}/bin/java"

if [[ ! -x "$JAVA_BIN" ]]; then
  JAVA_BIN="java"
fi

mkdir -p "$STORAGE_DIR"

if [[ -f "$PID_FILE" ]]; then
  EXISTING_PID="$(cat "$PID_FILE" 2>/dev/null || true)"
  if [[ -n "${EXISTING_PID}" ]] && kill -0 "$EXISTING_PID" 2>/dev/null; then
    echo "Parser service already running. PID=$EXISTING_PID"
    exit 0
  fi
  rm -f "$PID_FILE"
fi

cd "$PACKAGE_DIR"
nohup "$JAVA_BIN" -Xmx512M -Dfile.encoding=UTF-8 -jar "$JAR_PATH" >>"$STDOUT_FILE" 2>>"$STDERR_FILE" &
echo $! >"$PID_FILE"
echo "Parser service started. PID=$(cat "$PID_FILE")"
