USE sportbet;

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, status)
VALUES (71001, 60001, 'BJ-CLASSIC-01', 'Classic Blackjack', 'BLACKJACK', 10.0000, 5000.0000, '{"min":10,"max":5000}', 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name), game_type = VALUES(game_type), status = VALUES(status);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, status)
VALUES (72001, 60001, 'RL-EUROPEAN-01', 'European Roulette', 'ROULETTE', 1.0000, 10000.0000, '{"min":1,"max":10000}', 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name), game_type = VALUES(game_type), status = VALUES(status);

INSERT INTO blackjack_table (id, tenant_id, table_code, table_name, min_bet, max_bet, deck_count, status, sort_order)
VALUES (71001, 1, 'BJ-CLASSIC-01', 'Classic Blackjack', 10.0000, 5000.0000, 6, 1, 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name), status = VALUES(status);

INSERT INTO roulette_table (id, tenant_id, table_code, table_name, variant, min_bet, max_bet, status, sort_order)
VALUES (72001, 1, 'RL-EUROPEAN-01', 'European Roulette', 'EUROPEAN', 1.0000, 10000.0000, 1, 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name), status = VALUES(status);

SELECT id, table_code, game_type, status FROM casino_table WHERE game_type IN ('BLACKJACK', 'ROULETTE');
