#!/bin/bash
set -u
INIT_DIR="${1:-/tmp/init-fix}"
for f in "$INIT_DIR"/*.sql; do
  base=$(basename "$f")
  echo "==> $base"
  if mysql -usportbet -psportbet123 --default-character-set=utf8mb4 sportbet < "$f"; then
    echo "OK: $base"
  else
    echo "WARN: $base failed (exit $?)"
  fi
done
