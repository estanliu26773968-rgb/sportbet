-- Market Risk / Exposure System DDL
-- SportBet: market-level liability caps, user exposure, parlay aggregation
USE sportbet;

-- ==================== 盘口/选项维度敞口 ====================
CREATE TABLE IF NOT EXISTS market_exposure (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    match_id            BIGINT          NOT NULL COMMENT '赛事ID',
    odds_id             BIGINT          NOT NULL COMMENT '盘口选项ID（odds_info.id）',
    market_type         VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '玩法类型',
    selection           VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '投注选项',
    max_exposure        DECIMAL(18,4)   NOT NULL DEFAULT 500000.0000 COMMENT '最大赔付责任上限',
    current_exposure    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '已确认敞口（COMMITTED）',
    reserved_exposure   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '预占用敞口（RESERVED）',
    settled_exposure    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '已结算累计（审计）',
    version             INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_market_exposure_odds (tenant_id, odds_id),
    KEY idx_market_exposure_match (tenant_id, match_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘口选项维度风险敞口';

-- ==================== 用户维度敞口 ====================
CREATE TABLE IF NOT EXISTS user_exposure (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    currency            VARCHAR(16)     NOT NULL DEFAULT 'CNY' COMMENT '币种',
    max_exposure        DECIMAL(18,4)   NOT NULL DEFAULT 200000.0000 COMMENT '用户open exposure上限',
    current_exposure    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '已确认敞口',
    reserved_exposure   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '预占用敞口',
    settled_exposure    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '已结算累计',
    version             INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_exposure (tenant_id, user_id, currency)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户维度风险敞口';

-- ==================== 串关组合敞口 ====================
CREATE TABLE IF NOT EXISTS parlay_exposure (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '串关/投注单号 PL* / BO*',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    reservation_no      VARCHAR(32)     NOT NULL COMMENT '关联预占流水号',
    total_liability     DECIMAL(18,4)   NOT NULL COMMENT '串关总赔付责任 stake*(total_odds-1)',
    leg_count           INT             NOT NULL DEFAULT 0 COMMENT '串关腿数',
    leg_allocations_json JSON           NOT NULL COMMENT '各腿分摊 [{oddsId,matchId,allocatedLiability}]',
    state               VARCHAR(16)     NOT NULL DEFAULT 'RESERVED' COMMENT 'RESERVED/COMMITTED/RELEASED',
    idempotent_key      VARCHAR(64)     NOT NULL COMMENT '下单幂等键',
    version             INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_parlay_exposure_order (order_no),
    KEY idx_parlay_exposure_user (user_id, state)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='串关组合风险敞口';

-- ==================== 预占流水（状态机 + 幂等） ====================
CREATE TABLE IF NOT EXISTS exposure_reservation (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键',
    reservation_no      VARCHAR(32)     NOT NULL COMMENT '预占单号 EXP*',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    biz_type            VARCHAR(32)     NOT NULL COMMENT 'SPORT_BET/PARLAY_BET',
    biz_order_no        VARCHAR(32)     NOT NULL COMMENT '业务订单号',
    idempotent_key      VARCHAR(64)     NOT NULL COMMENT '幂等键',
    total_liability     DECIMAL(18,4)   NOT NULL COMMENT '总责任金额',
    currency            VARCHAR(16)     NOT NULL DEFAULT 'CNY',
    state               VARCHAR(16)     NOT NULL DEFAULT 'RESERVED' COMMENT 'RESERVED/COMMITTED/RELEASED',
    leg_details_json    JSON            NOT NULL COMMENT '分腿明细',
    expire_at           DATETIME        NOT NULL COMMENT '预占过期时间',
    commit_at           DATETIME        DEFAULT NULL COMMENT '提交时间',
    release_at          DATETIME        DEFAULT NULL COMMENT '释放时间',
    release_reason      VARCHAR(128)    DEFAULT NULL COMMENT '释放原因',
    version             INT             NOT NULL DEFAULT 0 COMMENT '乐观锁',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_exposure_reservation_no (reservation_no),
    UNIQUE KEY uk_exposure_user_idempotent (user_id, idempotent_key),
    UNIQUE KEY uk_exposure_biz_order (biz_order_no),
    KEY idx_exposure_reservation_state_expire (state, expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敞口预占流水';

-- ==================== 限额配置（运营） ====================
CREATE TABLE IF NOT EXISTS exposure_limit_config (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    scope_type          VARCHAR(16)     NOT NULL COMMENT 'GLOBAL/MATCH/MARKET/USER_TIER',
    scope_key           VARCHAR(64)     NOT NULL DEFAULT '' COMMENT 'scope标识，如 oddsId / matchId / VIP_GOLD',
    max_exposure        DECIMAL(18,4)   NOT NULL COMMENT '上限值',
    enabled             TINYINT         NOT NULL DEFAULT 1 COMMENT '0禁用 1启用',
    remark              VARCHAR(256)    DEFAULT NULL,
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_exposure_limit_scope (tenant_id, scope_type, scope_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敞口限额配置';

-- 默认限额种子
INSERT INTO exposure_limit_config (id, tenant_id, scope_type, scope_key, max_exposure, remark) VALUES
(340001, 1, 'GLOBAL', 'USER_DEFAULT', 200000.0000, '默认用户open exposure上限'),
(340002, 1, 'GLOBAL', 'MARKET_DEFAULT', 500000.0000, '默认单盘口赔付上限')
ON DUPLICATE KEY UPDATE max_exposure = VALUES(max_exposure);
