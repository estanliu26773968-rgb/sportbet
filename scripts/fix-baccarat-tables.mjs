#!/usr/bin/env node
import { spawnSync } from 'node:child_process'

const sql = `
USE sportbet;

CREATE TABLE IF NOT EXISTS baccarat_card_record (
    id BIGINT NOT NULL PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    round_id BIGINT NOT NULL,
    table_id BIGINT NOT NULL,
    round_no VARCHAR(32) NOT NULL,
    side VARCHAR(16) NOT NULL,
    card_index TINYINT NOT NULL,
    suit VARCHAR(8) NOT NULL,
    \`rank\` VARCHAR(4) NOT NULL,
    point_value TINYINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_baccarat_card_round (round_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS baccarat_settlement_record (
    id BIGINT NOT NULL PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    settlement_no VARCHAR(32) NOT NULL,
    order_id BIGINT NOT NULL,
    order_no VARCHAR(32) NOT NULL,
    user_id BIGINT NOT NULL,
    round_id BIGINT NOT NULL,
    round_no VARCHAR(32) NOT NULL,
    game_result VARCHAR(32) NOT NULL,
    total_stake DECIMAL(18,4) NOT NULL,
    total_payout DECIMAL(18,4) NOT NULL,
    net_amount DECIMAL(18,4) NOT NULL,
    settle_result VARCHAR(16) NOT NULL,
    settle_ledger_id BIGINT DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_baccarat_settlement_no (settlement_no),
    UNIQUE KEY uk_baccarat_settlement_order (order_id),
    KEY idx_baccarat_settlement_round (round_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS baccarat_statistics (
    id BIGINT NOT NULL PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    stat_date DATE NOT NULL,
    table_id BIGINT DEFAULT NULL,
    table_type VARCHAR(32) DEFAULT NULL,
    bet_amount DECIMAL(18,4) NOT NULL DEFAULT 0.0000,
    payout_amount DECIMAL(18,4) NOT NULL DEFAULT 0.0000,
    ggr DECIMAL(18,4) NOT NULL DEFAULT 0.0000,
    bettor_count INT NOT NULL DEFAULT 0,
    bet_order_count INT NOT NULL DEFAULT 0,
    round_count INT NOT NULL DEFAULT 0,
    online_peak INT NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_baccarat_stat (tenant_id, stat_date, table_id),
    KEY idx_baccarat_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SHOW TABLES LIKE 'baccarat%';
`

const r = spawnSync('mysql', [
  '--default-character-set=utf8mb4', '-h', '127.0.0.1', '-P', '3308',
  '-u', 'sportbet', '-psportbet123', 'sportbet',
], { input: sql, encoding: 'utf8' })
console.log(r.stdout || r.stderr)
process.exit(r.status === 0 ? 0 : 1)
