#!/bin/bash
# Scan all text columns in sportbet for likely garbled UTF-8 seed data.
MYSQL="mysql -usportbet -psportbet123 --default-character-set=utf8mb4 sportbet -N -B"

tables=$($MYSQL -e "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA='sportbet' AND TABLE_TYPE='BASE TABLE'")

found=0
while IFS= read -r table; do
  cols=$($MYSQL -e "SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='sportbet' AND TABLE_NAME='${table}' AND DATA_TYPE IN ('varchar','text','char','mediumtext','longtext','tinytext')")
  while IFS= read -r col; do
    [ -z "$col" ] && continue
    # skip columns that legitimately use {{ }} templates only
    count=$($MYSQL -e "SELECT COUNT(*) FROM \`${table}\` WHERE \`${col}\` IS NOT NULL AND \`${col}\` != '' AND (
      \`${col}\` LIKE '%??%'
      OR \`${col}\` REGEXP 'Ã|Â|æŸ|å…|é»|ç\"|ï¼|è¯|æŽ|å€|åˆ|çŽ|ä»|æ³|å·|é©|è´|æ´|åŠ|é‡|çº|å–|èŽ|å›|é£|å·'
    )")
    if [ "$count" != "0" ] && [ -n "$count" ]; then
      echo "TABLE=${table} COL=${col} COUNT=${count}"
      $MYSQL -e "SELECT CONCAT('PK:', \`${table}\`.*) FROM \`${table}\` WHERE \`${col}\` IS NOT NULL AND \`${col}\` != '' AND (
        \`${col}\` LIKE '%??%'
        OR \`${col}\` REGEXP 'Ã|Â|æŸ|å…|é»|ç\"|ï¼|è¯|æŽ|å€|åˆ|çŽ|ä»|æ³|å·|é©|è´|æ´|åŠ|é‡|çº|å–|èŽ|å›|é£|å·'
      ) LIMIT 5" 2>/dev/null | head -5
      found=$((found + count))
    fi
  done <<< "$cols"
done <<< "$tables"

echo "TOTAL_SUSPECT_ROWS=${found}"
