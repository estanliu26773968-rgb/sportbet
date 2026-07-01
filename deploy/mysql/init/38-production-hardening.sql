-- Production hardening: risk_case dimensions, reconcile dead-letter
ALTER TABLE risk_case
    ADD COLUMN match_id BIGINT NULL COMMENT '赛事ID' AFTER device_id,
    ADD COLUMN market_id BIGINT NULL COMMENT '盘口/odds ID' AFTER match_id;

ALTER TABLE risk_case ADD INDEX idx_risk_case_device (device_id);
ALTER TABLE risk_case ADD INDEX idx_risk_case_match_market (match_id, market_id);

CREATE TABLE IF NOT EXISTS risk_reconcile_dead_letter (
    id              BIGINT        NOT NULL PRIMARY KEY,
    tenant_id       BIGINT        NOT NULL DEFAULT 1,
    shard_id        INT           NOT NULL DEFAULT 0,
    target_key      VARCHAR(256)  NOT NULL,
    reconcile_type  VARCHAR(32)   NOT NULL DEFAULT 'MARKET_EXPOSURE',
    error_message   TEXT          NULL,
    payload_json    TEXT          NULL,
    retry_count     INT           NOT NULL DEFAULT 0,
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_dead_letter_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敞口对账失败死信';
