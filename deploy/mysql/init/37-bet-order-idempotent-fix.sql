-- Simplified idempotent migration (MySQL 8)
USE sportbet;

ALTER TABLE bet_order ADD COLUMN idempotent_key VARCHAR(64) NULL COMMENT '客户端幂等键' AFTER client_ip;
UPDATE bet_order SET idempotent_key = CONCAT('legacy-', order_no) WHERE idempotent_key IS NULL;
ALTER TABLE bet_order MODIFY idempotent_key VARCHAR(64) NOT NULL;
ALTER TABLE bet_order ADD UNIQUE KEY uk_bet_user_idempotent (user_id, idempotent_key);

ALTER TABLE sport_parlay_order ADD UNIQUE KEY uk_parlay_user_idempotent (user_id, idempotent_key);
