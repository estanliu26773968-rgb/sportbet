-- Run in Navicat on connection sportbet-final to verify you hit Docker 3308 with correct comments.
SELECT @@port AS server_port, @@character_set_client AS client_charset, @@character_set_connection AS conn_charset, DATABASE() AS db;

SELECT TABLE_NAME, TABLE_COMMENT
FROM information_schema.tables
WHERE table_schema = 'sportbet'
  AND TABLE_NAME IN ('account_change_log', 'activity', 'baccarat_table')
ORDER BY TABLE_NAME;

SELECT COLUMN_NAME, COLUMN_COMMENT
FROM information_schema.columns
WHERE table_schema = 'sportbet'
  AND TABLE_NAME = 'account_change_log'
  AND COLUMN_NAME IN ('change_no', 'username', 'remark')
ORDER BY COLUMN_NAME;

-- Expected: client_charset = utf8mb4
-- Navicat connection port should be 3308 (Docker maps host 3308 -> container 3306; @@port may still show 3306)
-- Expected comments: 账变记录 / 账变单号 / 用户名 / 备注
