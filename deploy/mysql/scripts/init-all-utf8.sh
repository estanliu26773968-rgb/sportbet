#!/bin/bash
set -u
INIT_DIR="${1:-/tmp/init-fix}"
MYSQL=(mysql -usportbet -psportbet123 --default-character-set=utf8mb4 sportbet)
for f in $(ls -1 "$INIT_DIR"/*.sql 2>/dev/null | sort); do
  base=$(basename "$f")
  echo "==> $base"
  if "${MYSQL[@]}" < "$f"; then
    echo "OK: $base"
  else
    echo "WARN: $base failed (exit $?)"
  fi
done
