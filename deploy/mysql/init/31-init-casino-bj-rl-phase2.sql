-- Phase 2: Blackjack / Roulette persistence supplements (MySQL 5.7/8.0 compatible)

USE sportbet;



-- game_state_json: run once; ignore duplicate column error on re-apply

SET @col_exists := (

    SELECT COUNT(1) FROM information_schema.COLUMNS

    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'blackjack_order' AND COLUMN_NAME = 'game_state_json'

);

SET @ddl := IF(@col_exists = 0,

    'ALTER TABLE blackjack_order ADD COLUMN game_state_json JSON NULL COMMENT ''牌靴与手牌运行时状态JSON'' AFTER debug_seed',

    'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;



SET @idx_exists := (

    SELECT COUNT(1) FROM information_schema.STATISTICS

    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'blackjack_order' AND INDEX_NAME = 'idx_blackjack_order_user_id'

);

SET @ddl := IF(@idx_exists = 0, 'CREATE INDEX idx_blackjack_order_user_id ON blackjack_order (user_id)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;



SET @idx_exists := (

    SELECT COUNT(1) FROM information_schema.STATISTICS

    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'blackjack_order' AND INDEX_NAME = 'idx_blackjack_order_status'

);

SET @ddl := IF(@idx_exists = 0, 'CREATE INDEX idx_blackjack_order_status ON blackjack_order (status)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;



SET @idx_exists := (

    SELECT COUNT(1) FROM information_schema.STATISTICS

    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'blackjack_order' AND INDEX_NAME = 'idx_blackjack_order_created_at'

);

SET @ddl := IF(@idx_exists = 0, 'CREATE INDEX idx_blackjack_order_created_at ON blackjack_order (created_at)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;



SET @idx_exists := (

    SELECT COUNT(1) FROM information_schema.STATISTICS

    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'roulette_order' AND INDEX_NAME = 'idx_roulette_order_user_id'

);

SET @ddl := IF(@idx_exists = 0, 'CREATE INDEX idx_roulette_order_user_id ON roulette_order (user_id)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;



SET @idx_exists := (

    SELECT COUNT(1) FROM information_schema.STATISTICS

    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'roulette_order' AND INDEX_NAME = 'idx_roulette_order_status'

);

SET @ddl := IF(@idx_exists = 0, 'CREATE INDEX idx_roulette_order_status ON roulette_order (status)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;



SET @idx_exists := (

    SELECT COUNT(1) FROM information_schema.STATISTICS

    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'roulette_order' AND INDEX_NAME = 'idx_roulette_order_created_at'

);

SET @ddl := IF(@idx_exists = 0, 'CREATE INDEX idx_roulette_order_created_at ON roulette_order (created_at)', 'SELECT 1');

PREPARE stmt FROM @ddl;

EXECUTE stmt;

DEALLOCATE PREPARE stmt;

