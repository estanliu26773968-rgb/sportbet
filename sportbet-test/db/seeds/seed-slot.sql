-- SportBet 老虎机模块测试种子数据
USE sportbet;

INSERT INTO slot_provider (id, provider_code, provider_name, api_endpoint, api_key, callback_secret, status)
VALUES (30001, 'PG_SOFT', 'PG Soft', 'https://mock.pgsoft.com/api',
        'mock-pgsoft-key', 'sportbet-slot-result-secret', 1)
ON DUPLICATE KEY UPDATE provider_name = VALUES(provider_name);

INSERT INTO slot_game (id, provider_id, game_code, game_name, game_type, rtp,
                       min_bet, max_bet, has_jackpot, has_free_spin, jackpot_pool, status, sort_order)
VALUES (70001, 30001, 'fortune-tiger', 'Fortune Tiger', 'SLOTS', 0.9600,
        1.0000, 500.0000, 1, 1, 100000.0000, 1, 1)
ON DUPLICATE KEY UPDATE game_name = VALUES(game_name), status = 1;
