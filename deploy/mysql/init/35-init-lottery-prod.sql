-- ============================================================
-- 35-init-lottery-prod.sql
-- Lottery production enhancements
-- ============================================================

USE sportbet;

ALTER TABLE lottery_order
    ADD COLUMN bet_mode TINYINT NOT NULL DEFAULT 1 COMMENT '1 single 2 compound' AFTER period;

ALTER TABLE lottery_order
    ADD COLUMN idempotent_key VARCHAR(64) DEFAULT NULL COMMENT 'idempotent key' AFTER prize_ledger_id;

ALTER TABLE lottery_order
    ADD COLUMN client_ip VARCHAR(45) DEFAULT NULL COMMENT 'client ip' AFTER idempotent_key;

ALTER TABLE lottery_order
    ADD COLUMN chase_seq INT DEFAULT NULL COMMENT 'chase sequence' AFTER chase_remaining;

CREATE INDEX idx_lottery_order_idempotent ON lottery_order (user_id, idempotent_key);

ALTER TABLE lottery_issue
    ADD COLUMN prize_pool DECIMAL(18,4) DEFAULT 0.0000 COMMENT 'prize pool' AFTER draw_numbers;

ALTER TABLE lottery_issue
    ADD COLUMN total_bet_amount DECIMAL(18,4) DEFAULT 0.0000 COMMENT 'total bet amount' AFTER prize_pool;

ALTER TABLE lottery_issue
    ADD COLUMN total_bet_count BIGINT DEFAULT 0 COMMENT 'total bet count' AFTER total_bet_amount;

ALTER TABLE lottery_issue
    ADD COLUMN version INT NOT NULL DEFAULT 0 COMMENT 'optimistic lock' AFTER status;

ALTER TABLE lottery_result
    ADD COLUMN callback_id VARCHAR(64) DEFAULT NULL COMMENT 'callback id' AFTER draw_time;

ALTER TABLE lottery_result
    ADD COLUMN sign_verified TINYINT NOT NULL DEFAULT 0 COMMENT 'sign verified' AFTER callback_id;

ALTER TABLE lottery_result
    ADD COLUMN raw_payload JSON DEFAULT NULL COMMENT 'raw payload' AFTER sign_verified;

ALTER TABLE lottery_result
    ADD COLUMN confirmed_at DATETIME DEFAULT NULL COMMENT 'confirmed at' AFTER status;

CREATE TABLE IF NOT EXISTS lottery_bet_line (
    id              BIGINT          NOT NULL PRIMARY KEY,
    order_no        VARCHAR(32)     NOT NULL,
    line_no         INT             NOT NULL,
    numbers         VARCHAR(128)    NOT NULL,
    status          TINYINT         NOT NULL DEFAULT 0,
    prize_level     INT             DEFAULT NULL,
    prize_amount    DECIMAL(18,4)   DEFAULT 0.0000,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_order_line (order_no, line_no),
    KEY idx_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='lottery bet lines';
