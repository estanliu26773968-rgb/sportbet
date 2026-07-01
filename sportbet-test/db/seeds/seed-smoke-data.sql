-- SportBet Smoke 全量测试种子数据
-- 执行：mysql -u sportbet -p sportbet < db/seeds/seed-smoke-data.sql
-- 分模块种子：seed-sports.sql / seed-casino.sql / seed-slot.sql / seed-lottery.sql

USE sportbet;

-- ==================== Sportsbook (see seed-sports.sql) ====================
INSERT INTO match_info (id, external_id, sport_type, league_name, home_team, away_team,
                        home_score, away_score, match_status, bet_status, start_time)
VALUES
    (50001, 'EXT-50001', 'FOOTBALL', '英超', '曼联', '利物浦', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR)),
    (50002, 'EXT-50002', 'FOOTBALL', '西甲', '皇马', '巴萨', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR)),
    (50003, 'EXT-50003', 'FOOTBALL', '德甲', '拜仁', '多特', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR)),
    (50004, 'EXT-50004', 'FOOTBALL', '意甲', '尤文', '国米', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR)),
    (50005, 'EXT-50005', 'FOOTBALL', '法甲', '巴黎', '马赛', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR)),
    (10001, 'EXT-10001', 'BASKETBALL', 'NBA', '湖人', '勇士', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR)),
    (10002, 'EXT-10002', 'BASKETBALL', 'NBA', '凯尔特人', '热火', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR)),
    (10003, 'EXT-10003', 'BASKETBALL', 'NBA', '雄鹿', '尼克斯', 0, 0, 0, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR))
ON DUPLICATE KEY UPDATE
    match_status = 0, bet_status = 0, home_score = 0, away_score = 0,
    start_time = DATE_ADD(NOW(), INTERVAL 2 HOUR);

INSERT INTO odds_info (id, match_id, external_id, market_type, bet_type, selection,
                       handicap, odds, status, version)
VALUES
    (50001, 50001, 'ODDS-50001', '1X2', 'PRE_MATCH', 'HOME', NULL, 2.1500, 0, 1),
    (50002, 50001, 'ODDS-50002', '1X2', 'PRE_MATCH', 'DRAW', NULL, 3.2000, 0, 1),
    (50003, 50001, 'ODDS-50003', '1X2', 'PRE_MATCH', 'AWAY', NULL, 3.5000, 0, 1),
    (500020, 50002, 'ODDS-500020', '1X2', 'PRE_MATCH', 'HOME', NULL, 2.4000, 0, 1),
    (500021, 50002, 'ODDS-500021', '1X2', 'PRE_MATCH', 'DRAW', NULL, 3.1000, 0, 1),
    (500022, 50002, 'ODDS-500022', '1X2', 'PRE_MATCH', 'AWAY', NULL, 2.9000, 0, 1),
    (500030, 50003, 'ODDS-500030', '1X2', 'PRE_MATCH', 'HOME', NULL, 1.8500, 0, 1),
    (500031, 50003, 'ODDS-500031', '1X2', 'PRE_MATCH', 'DRAW', NULL, 3.5000, 0, 1),
    (500032, 50003, 'ODDS-500032', '1X2', 'PRE_MATCH', 'AWAY', NULL, 4.2000, 0, 1),
    (500040, 50004, 'ODDS-500040', '1X2', 'PRE_MATCH', 'HOME', NULL, 2.2000, 0, 1),
    (500041, 50004, 'ODDS-500041', '1X2', 'PRE_MATCH', 'DRAW', NULL, 3.0000, 0, 1),
    (500042, 50004, 'ODDS-500042', '1X2', 'PRE_MATCH', 'AWAY', NULL, 3.4000, 0, 1),
    (500050, 50005, 'ODDS-500050', '1X2', 'PRE_MATCH', 'HOME', NULL, 1.9500, 0, 1),
    (500051, 50005, 'ODDS-500051', '1X2', 'PRE_MATCH', 'DRAW', NULL, 3.3000, 0, 1),
    (500052, 50005, 'ODDS-500052', '1X2', 'PRE_MATCH', 'AWAY', NULL, 3.8000, 0, 1),
    (100010, 10001, 'ODDS-100010', '1X2', 'PRE_MATCH', 'HOME', NULL, 1.7200, 0, 1),
    (100011, 10001, 'ODDS-100011', '1X2', 'PRE_MATCH', 'DRAW', NULL, 3.8000, 0, 1),
    (100012, 10001, 'ODDS-100012', '1X2', 'PRE_MATCH', 'AWAY', NULL, 2.1500, 0, 1),
    (100020, 10002, 'ODDS-100020', '1X2', 'PRE_MATCH', 'HOME', NULL, 1.6500, 0, 1),
    (100021, 10002, 'ODDS-100021', '1X2', 'PRE_MATCH', 'DRAW', NULL, 4.0000, 0, 1),
    (100022, 10002, 'ODDS-100022', '1X2', 'PRE_MATCH', 'AWAY', NULL, 2.3000, 0, 1),
    (100030, 10003, 'ODDS-100030', '1X2', 'PRE_MATCH', 'HOME', NULL, 1.8800, 0, 1),
    (100031, 10003, 'ODDS-100031', '1X2', 'PRE_MATCH', 'DRAW', NULL, 3.6000, 0, 1),
    (100032, 10003, 'ODDS-100032', '1X2', 'PRE_MATCH', 'AWAY', NULL, 2.0500, 0, 1)
ON DUPLICATE KEY UPDATE
    odds = VALUES(odds), status = 0, version = 1;

-- ==================== Casino ====================
INSERT INTO casino_provider (id, provider_code, provider_name, api_endpoint, api_key, callback_secret, status)
VALUES (60001, 'EVOLUTION', 'Evolution Gaming', 'https://mock.evolution.com/api',
        'mock-evolution-key', 'sportbet-casino-result-secret', 1)
ON DUPLICATE KEY UPDATE provider_name = VALUES(provider_name);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type,
                          min_bet, max_bet, bet_limit_json, dealer_name,
                          current_round_no, online_players, status)
VALUES (60001, 60001, 'BAC-01', '百家乐A桌', 'BACCARAT',
        10.0000, 5000.0000,
        '{"BANKER":{"min":10,"max":5000},"PLAYER":{"min":10,"max":5000},"TIE":{"min":10,"max":500}}',
        '荷官小美', 'R20260001', 0, 1)
ON DUPLICATE KEY UPDATE
    current_round_no = 'R20260001', status = 1;

-- ==================== Slot ====================
INSERT INTO slot_provider (id, provider_code, provider_name, api_endpoint, api_key, callback_secret, status)
VALUES (30001, 'PG_SOFT', 'PG Soft', 'https://mock.pgsoft.com/api',
        'mock-pgsoft-key', 'sportbet-slot-result-secret', 1)
ON DUPLICATE KEY UPDATE provider_name = VALUES(provider_name);

INSERT INTO slot_game (id, provider_id, game_code, game_name, game_type, rtp,
                       min_bet, max_bet, has_jackpot, has_free_spin, jackpot_pool, status, sort_order)
VALUES (70001, 30001, 'fortune-tiger', 'Fortune Tiger', 'SLOTS', 0.9600,
        1.0000, 500.0000, 1, 1, 100000.0000, 1, 1)
ON DUPLICATE KEY UPDATE game_name = VALUES(game_name), status = 1;

-- ==================== Lottery ====================
INSERT INTO lottery_issue (id, issue_no, lottery_type, sale_start, sale_end, draw_time, status)
VALUES (80001, '2026001', 'SSQ', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), NULL, 0)
ON DUPLICATE KEY UPDATE
    sale_start = DATE_SUB(NOW(), INTERVAL 1 DAY),
    sale_end = DATE_ADD(NOW(), INTERVAL 2 DAY),
    draw_time = NULL,
    draw_numbers = NULL,
    status = 0;
