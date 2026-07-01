#!/bin/bash
# Run all init SQL with utf8mb4 client charset (fixes garbled COMMENT on Windows Docker).
set -u
INIT_DIR="${INIT_DIR:-/opt/sportbet-init}"
for f in $(ls -1 "$INIT_DIR"/*.sql 2>/dev/null | sort); do
  base=$(basename "$f")
  echo "==> $base"
  if mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" --default-character-set=utf8mb4 "${MYSQL_DATABASE}" < "$f"; then
    echo "OK: $base"
  else
    echo "WARN: $base failed (exit $?)"
  fi
done
