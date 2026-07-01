-- Baccarat side-bet extension: odds config + bet limits + order settle detail
USE sportbet;

CREATE TABLE IF NOT EXISTS baccarat_odds_config (
    bet_area                VARCHAR(32)     NOT NULL PRIMARY KEY COMMENT '投注区域编码',
    area_desc               VARCHAR(64)     NOT NULL COMMENT '玩法中文名称',
    total_return_multiplier DECIMAL(10,4)   NOT NULL COMMENT '总返还倍数（含本金）',
    profit_odds_hint        VARCHAR(32)     NOT NULL COMMENT '净赔率提示',
    status                  TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0停用 1启用',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='百家乐赔率配置';

INSERT INTO baccarat_odds_config (bet_area, area_desc, total_return_multiplier, profit_odds_hint) VALUES
    ('BANKER', 'Banker', 1.9500, '0.95'),
    ('PLAYER', 'Player', 2.0000, '1'),
    ('TIE', 'Tie', 9.0000, '8'),
    ('BANKER_PAIR', 'Banker Pair', 12.0000, '11'),
    ('PLAYER_PAIR', 'Player Pair', 12.0000, '11'),
    ('ANY_PAIR', 'Any Pair', 6.0000, '5'),
    ('PERFECT_PAIR', 'Perfect Pair', 26.0000, '25'),
    ('LUCKY_6', 'Lucky 6', 13.0000, '12/20'),
    ('SUPER_6', 'Super 6', 16.0000, '15'),
    ('PANDA_8', 'Panda 8', 26.0000, '25'),
    ('DRAGON_BONUS', 'Dragon Bonus', 2.0000, '1-30')
ON DUPLICATE KEY UPDATE
    area_desc = VALUES(area_desc),
    total_return_multiplier = VALUES(total_return_multiplier),
    profit_odds_hint = VALUES(profit_odds_hint);

SET @col_exists := (
    SELECT COUNT(1) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'baccarat_bet_order' AND COLUMN_NAME = 'settle_areas_json'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE baccarat_bet_order ADD COLUMN settle_areas_json JSON NULL COMMENT ''各投注区域派彩明细JSON'' AFTER bet_areas_json',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE baccarat_table SET bet_limit_json = JSON_SET(
    COALESCE(bet_limit_json, JSON_OBJECT()),
    '$.ANY_PAIR', JSON_OBJECT('min', 10, 'max', 200),
    '$.PERFECT_PAIR', JSON_OBJECT('min', 10, 'max', 100),
    '$.LUCKY_6', JSON_OBJECT('min', 10, 'max', 200),
    '$.SUPER_6', JSON_OBJECT('min', 10, 'max', 200),
    '$.PANDA_8', JSON_OBJECT('min', 10, 'max', 100),
    '$.DRAGON_BONUS', JSON_OBJECT('min', 10, 'max', 200)
) WHERE id IN (70001, 70002, 70003, 70004);

UPDATE casino_table ct
JOIN baccarat_table bt ON ct.id = bt.id
SET ct.bet_limit_json = bt.bet_limit_json
WHERE ct.game_type = 'BACCARAT';
