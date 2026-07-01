#!/usr/bin/env node
import { readFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const __dirname = dirname(fileURLToPath(import.meta.url))
const sql = `
USE sportbet;
INSERT INTO baccarat_table (id, tenant_id, table_code, table_name, table_type, hall_code, min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status, sort_order) VALUES
(70001, 1, 'BAC-CLASSIC-01', 'Classic A', 'CLASSIC', 'MAIN', 10, 5000, '{"BANKER":{"min":10,"max":5000},"PLAYER":{"min":10,"max":5000},"TIE":{"min":10,"max":500}}', 'Dealer A', 'BR70001001', 12, 1, 1),
(70002, 1, 'BAC-SPEED-01', 'Speed Baccarat', 'SPEED', 'SPEED', 10, 3000, '{"BANKER":{"min":10,"max":3000},"PLAYER":{"min":10,"max":3000}}', 'Dealer B', 'BR70002001', 28, 1, 2),
(70003, 1, 'BAC-CLASSIC-02', 'Classic B', 'CLASSIC', 'MAIN', 50, 20000, '{"BANKER":{"min":50,"max":20000},"PLAYER":{"min":50,"max":20000}}', 'Dealer C', 'BR70003001', 5, 1, 3),
(70004, 1, 'BAC-FLAGSHIP-01', 'Flagship VIP', 'FLAGSHIP', 'VIP', 100, 50000, '{}', 'Dealer Royal', NULL, 0, 0, 4)
ON DUPLICATE KEY UPDATE table_name=VALUES(table_name), status=VALUES(status);
INSERT INTO casino_provider (id, provider_code, provider_name, api_endpoint, api_key, callback_secret, status)
VALUES (60001, 'SPORTBET_LIVE', 'SportBet Live', 'internal', 'internal-key', 'sportbet-baccarat-secret', 1)
ON DUPLICATE KEY UPDATE provider_name=VALUES(provider_name);
INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status)
SELECT 70001, 60001, table_code, table_name, 'BACCARAT', min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status FROM baccarat_table WHERE id=70001
ON DUPLICATE KEY UPDATE table_name=VALUES(table_name), status=VALUES(status);
INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status)
SELECT 70002, 60001, table_code, table_name, 'BACCARAT', min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status FROM baccarat_table WHERE id=70002
ON DUPLICATE KEY UPDATE table_name=VALUES(table_name), status=VALUES(status);
INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status)
SELECT 70003, 60001, table_code, table_name, 'BACCARAT', min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status FROM baccarat_table WHERE id=70003
ON DUPLICATE KEY UPDATE table_name=VALUES(table_name), status=VALUES(status);
SELECT id, table_name, status FROM baccarat_table;
`

const r = spawnSync('mysql', [
  '--default-character-set=utf8mb4', '-h', '127.0.0.1', '-P', '3308',
  '-u', 'sportbet', '-psportbet123', 'sportbet',
], { input: sql, encoding: 'utf8' })
console.log(r.stdout || r.stderr)
process.exit(r.status === 0 ? 0 : 1)
