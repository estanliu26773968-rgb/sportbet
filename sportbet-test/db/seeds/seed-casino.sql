-- SportBet 真人娱乐场模块测试种子数据
USE sportbet;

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
