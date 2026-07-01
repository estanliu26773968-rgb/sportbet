-- P2/P3/P4 Risk Control System (Limit Engine, Risk Case, Reconcile, Reports)
USE sportbet;

-- ==================== P2: Reconcile Log ====================
CREATE TABLE IF NOT EXISTS risk_reconcile_log (
    id              BIGINT       NOT NULL PRIMARY KEY,
    tenant_id       BIGINT       NOT NULL DEFAULT 1,
    reconcile_type  VARCHAR(32)  NOT NULL COMMENT 'MARKET_EXPOSURE / USER_EXPOSURE',
    target_key      VARCHAR(128) NOT NULL COMMENT 'redis key or entity id',
    mysql_current   DECIMAL(18,4) NOT NULL DEFAULT 0,
    mysql_reserved  DECIMAL(18,4) NOT NULL DEFAULT 0,
    redis_current   DECIMAL(18,4) NOT NULL DEFAULT 0,
    redis_reserved  DECIMAL(18,4) NOT NULL DEFAULT 0,
    diff_amount     DECIMAL(18,4) NOT NULL DEFAULT 0,
    auto_fixed      TINYINT      NOT NULL DEFAULT 0,
    fix_action      VARCHAR(64)  NULL,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rrl_type_time (reconcile_type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Exposure Redis vs MySQL reconcile log';

-- ==================== P3: Limit Config Tables ====================
CREATE TABLE IF NOT EXISTS user_limit_config (
    id                  BIGINT        NOT NULL PRIMARY KEY,
    tenant_id           BIGINT        NOT NULL DEFAULT 1,
    user_id             BIGINT        NOT NULL,
    currency            VARCHAR(8)    NOT NULL DEFAULT 'CNY',
    daily_bet_limit     DECIMAL(18,4) NULL,
    daily_loss_limit    DECIMAL(18,4) NULL,
    daily_profit_limit  DECIMAL(18,4) NULL,
    single_bet_limit    DECIMAL(18,4) NULL,
    single_parlay_limit DECIMAL(18,4) NULL,
    status              TINYINT       NOT NULL DEFAULT 1,
    remark              VARCHAR(256)  NULL,
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_limit (tenant_id, user_id, currency)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户限额配置';

CREATE TABLE IF NOT EXISTS match_limit_config (
    id                  BIGINT        NOT NULL PRIMARY KEY,
    tenant_id           BIGINT        NOT NULL DEFAULT 1,
    match_id            BIGINT        NOT NULL,
    match_max_exposure  DECIMAL(18,4) NULL,
    match_max_payout    DECIMAL(18,4) NULL,
    status              TINYINT       NOT NULL DEFAULT 1,
    remark              VARCHAR(256)  NULL,
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_match_limit (tenant_id, match_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='赛事限额配置';

CREATE TABLE IF NOT EXISTS market_limit_config (
    id                  BIGINT        NOT NULL PRIMARY KEY,
    tenant_id           BIGINT        NOT NULL DEFAULT 1,
    odds_id             BIGINT        NOT NULL,
    market_max_exposure DECIMAL(18,4) NULL,
    market_max_payout   DECIMAL(18,4) NULL,
    status              TINYINT       NOT NULL DEFAULT 1,
    remark              VARCHAR(256)  NULL,
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_market_limit (tenant_id, odds_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘口限额配置';

CREATE TABLE IF NOT EXISTS league_limit_config (
    id                  BIGINT        NOT NULL PRIMARY KEY,
    tenant_id           BIGINT        NOT NULL DEFAULT 1,
    league_id           BIGINT        NOT NULL,
    league_max_exposure DECIMAL(18,4) NULL,
    league_max_payout   DECIMAL(18,4) NULL,
    status              TINYINT       NOT NULL DEFAULT 1,
    remark              VARCHAR(256)  NULL,
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_league_limit (tenant_id, league_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联赛限额配置';

CREATE TABLE IF NOT EXISTS vip_tier_limit_config (
    id                  BIGINT        NOT NULL PRIMARY KEY,
    tenant_id           BIGINT        NOT NULL DEFAULT 1,
    vip_tier            VARCHAR(16)   NOT NULL COMMENT 'VIP0-VIP5',
    daily_bet_limit     DECIMAL(18,4) NOT NULL,
    daily_loss_limit    DECIMAL(18,4) NOT NULL,
    daily_profit_limit  DECIMAL(18,4) NULL,
    single_bet_limit    DECIMAL(18,4) NOT NULL,
    single_parlay_limit DECIMAL(18,4) NOT NULL,
    status              TINYINT       NOT NULL DEFAULT 1,
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_vip_tier_limit (tenant_id, vip_tier)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VIP等级默认限额';

-- ==================== P3: Risk Case ====================
CREATE TABLE IF NOT EXISTS risk_case (
    id              BIGINT       NOT NULL PRIMARY KEY,
    case_no         VARCHAR(32)  NOT NULL,
    tenant_id       BIGINT       NOT NULL DEFAULT 1,
    user_id         BIGINT       NOT NULL,
    username        VARCHAR(64)  NULL,
    biz_type        VARCHAR(32)  NOT NULL,
    biz_order_no    VARCHAR(64)  NULL,
    risk_score      INT          NOT NULL DEFAULT 0,
    decision        VARCHAR(16)  NOT NULL,
    hit_rules_json  TEXT         NULL,
    status          VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    reviewer_id     BIGINT       NULL,
    reviewer_name   VARCHAR(64)  NULL,
    review_remark   VARCHAR(512) NULL,
    client_ip       VARCHAR(64)  NULL,
    device_id       VARCHAR(128) NULL,
    reviewed_at     DATETIME     NULL,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_case_no (case_no),
    INDEX idx_risk_case_user (user_id, status),
    INDEX idx_risk_case_status (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风险审核案件';

-- ==================== P4: Exposure Report Snapshot ====================
CREATE TABLE IF NOT EXISTS risk_exposure_report (
    id                  BIGINT        NOT NULL PRIMARY KEY,
    tenant_id           BIGINT        NOT NULL DEFAULT 1,
    report_date         DATE          NOT NULL,
    dimension_type      VARCHAR(16)   NOT NULL COMMENT 'LEAGUE/MATCH/MARKET/USER',
    dimension_id        VARCHAR(64)   NOT NULL,
    dimension_name      VARCHAR(128)  NULL,
    bet_amount          DECIMAL(18,4) NOT NULL DEFAULT 0,
    payout_amount       DECIMAL(18,4) NOT NULL DEFAULT 0,
    current_exposure    DECIMAL(18,4) NOT NULL DEFAULT 0,
    max_exposure        DECIMAL(18,4) NOT NULL DEFAULT 0,
    reserved_exposure   DECIMAL(18,4) NOT NULL DEFAULT 0,
    utilization_rate    DECIMAL(8,4)  NOT NULL DEFAULT 0,
    period_type         VARCHAR(8)    NOT NULL DEFAULT 'DAY' COMMENT 'DAY/W7/M30',
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_report_dim (tenant_id, report_date, dimension_type, dimension_id, period_type),
    INDEX idx_report_date (report_date, dimension_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风险敞口报表快照';

-- ==================== Device tracking ====================
CREATE TABLE IF NOT EXISTS user_device_log (
    id          BIGINT       NOT NULL PRIMARY KEY,
    tenant_id   BIGINT       NOT NULL DEFAULT 1,
    user_id     BIGINT       NOT NULL,
    device_id   VARCHAR(128) NOT NULL,
    client_ip   VARCHAR(64)  NULL,
    last_seen   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_device (tenant_id, user_id, device_id),
    INDEX idx_device_users (device_id, last_seen)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户设备指纹';

-- ==================== VIP tier default limits ====================
INSERT INTO vip_tier_limit_config (id, tenant_id, vip_tier, daily_bet_limit, daily_loss_limit, daily_profit_limit, single_bet_limit, single_parlay_limit) VALUES
(360001, 1, 'VIP0', 10000.0000, 5000.0000, 20000.0000, 500.0000, 200.0000),
(360002, 1, 'VIP1', 30000.0000, 15000.0000, 50000.0000, 1000.0000, 500.0000),
(360003, 1, 'VIP2', 80000.0000, 40000.0000, 120000.0000, 3000.0000, 1500.0000),
(360004, 1, 'VIP3', 200000.0000, 100000.0000, 300000.0000, 8000.0000, 4000.0000),
(360005, 1, 'VIP4', 500000.0000, 250000.0000, 800000.0000, 20000.0000, 10000.0000),
(360006, 1, 'VIP5', 1000000.0000, 500000.0000, 2000000.0000, 50000.0000, 25000.0000)
ON DUPLICATE KEY UPDATE daily_bet_limit = VALUES(daily_bet_limit);

-- Additional risk rules
INSERT INTO risk_rule (id, rule_code, rule_name, dimension, score_weight, condition_json, action, sort_order, status) VALUES
(191007, 'MULTI_ACCOUNT_DEVICE', '同设备多账号', 'MULTI_ACCOUNT', 35, '{"maxAccountsOnDevice":3,"windowHours":24}', 'REVIEW', 7, 1),
(191008, 'BONUS_ABUSE_PATTERN', '红利滥用', 'BONUS_ABUSE', 30, '{"minDepositRatio":0.1,"maxBonusBetsPerDay":20}', 'REVIEW', 8, 1)
ON DUPLICATE KEY UPDATE rule_name = VALUES(rule_name);

-- RBAC menu seeds for 风控中心
INSERT INTO sys_permission (id, permission_code, permission_name, module, permission_type, parent_id, route_path, icon, sort_order, status) VALUES
(360101, 'risk:center', '风控中心', 'risk', 'MENU', 0, '/risk', 'Warning', 35, 1),
(360102, 'risk:rule', '风险规则', 'risk', 'MENU', 360101, '/risk/rules', 'Setting', 1, 1),
(360103, 'risk:market-limit', '市场限额', 'risk', 'MENU', 360101, '/risk/market-limit', 'Coin', 2, 1),
(360104, 'risk:user-limit', '用户限额', 'risk', 'MENU', 360101, '/risk/user-limit', 'User', 3, 1),
(360105, 'risk:league-limit', '联赛限额', 'risk', 'MENU', 360101, '/risk/league-limit', 'Trophy', 4, 1),
(360106, 'risk:match-limit', '赛事限额', 'risk', 'MENU', 360101, '/risk/match-limit', 'Football', 5, 1),
(360107, 'risk:odds-limit', '盘口限额', 'risk', 'MENU', 360101, '/risk/odds-limit', 'Grid', 6, 1),
(360108, 'risk:review', '风险审核', 'risk', 'MENU', 360101, '/risk/review', 'View', 7, 1),
(360109, 'risk:report', '风险报表', 'risk', 'MENU', 360101, '/risk/report', 'DataAnalysis', 8, 1),
(360110, 'risk:exposure', 'Exposure监控', 'risk', 'MENU', 360101, '/risk/exposure', 'Monitor', 9, 1)
ON DUPLICATE KEY UPDATE permission_name = VALUES(permission_name);
