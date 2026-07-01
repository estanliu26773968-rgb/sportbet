-- SportBet Moneyline & Parlay Module DDL
USE sportbet;

-- ==================== 独赢运动配置 ====================
CREATE TABLE IF NOT EXISTS sport_moneyline_config (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    sport_type          VARCHAR(32)     NOT NULL COMMENT '运动类型：FOOTBALL/BASKETBALL/TENNIS等',
    draw_mode           VARCHAR(32)     NOT NULL DEFAULT 'VOID_ON_DRAW' COMMENT '和局处理：NONE/VOID_ON_DRAW/INCLUDE_DRAW',
    enabled_pre_match   TINYINT         NOT NULL DEFAULT 1 COMMENT '是否开放赛前盘：0否 1是',
    enabled_live        TINYINT         NOT NULL DEFAULT 1 COMMENT '是否开放滚球盘：0否 1是',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_moneyline_sport (tenant_id, sport_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='独赢盘运动配置';

-- ==================== 串关运营配置 ====================
CREATE TABLE IF NOT EXISTS sport_parlay_config (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    max_parlay_count    INT             NOT NULL DEFAULT 8 COMMENT '最大串关场次',
    min_stake           DECIMAL(18,4)   NOT NULL DEFAULT 10.0000 COMMENT '单注最低限额',
    max_stake           DECIMAL(18,4)   NOT NULL DEFAULT 50000.0000 COMMENT '单注最高限额',
    allow_same_match    TINYINT         NOT NULL DEFAULT 0 COMMENT '是否允许同场多选：0禁止 1允许',
    odds_change_policy  VARCHAR(32)     NOT NULL DEFAULT 'REQUIRE_RECONFIRM' COMMENT '赔率变动策略',
    enabled             TINYINT         NOT NULL DEFAULT 1 COMMENT '是否启用：0否 1是',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_parlay_config_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='串关配置';

-- ==================== 串关主单 ====================
CREATE TABLE IF NOT EXISTS sport_parlay_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '串关注单号',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    bet_type            VARCHAR(16)     NOT NULL DEFAULT 'PRE_MATCH' COMMENT '投注类型：PRE_MATCH/LIVE',
    bet_count           INT             NOT NULL COMMENT '串关场次',
    stake_amount        DECIMAL(18,4)   NOT NULL COMMENT '投注本金',
    total_odds          DECIMAL(12,4)   NOT NULL COMMENT '串关总赔率',
    potential_win       DECIMAL(18,4)   NOT NULL COMMENT '预计可赢金额',
    actual_win          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '实际派彩金额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '注单状态：PENDING/ACCEPTED/SETTLED/CANCELLED',
    settle_status       VARCHAR(16)     DEFAULT NULL COMMENT '结算结果：WIN/LOSE/VOID/HALF_WIN/HALF_LOSE',
    freeze_ledger_id    BIGINT          DEFAULT NULL COMMENT '冻结账变流水ID',
    settle_ledger_id    BIGINT          DEFAULT NULL COMMENT '结算账变流水ID',
    idempotent_key      VARCHAR(64)     NOT NULL COMMENT '幂等键',
    client_ip           VARCHAR(64)     DEFAULT NULL COMMENT '客户端IP',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算时间',
    UNIQUE KEY uk_parlay_order_no (order_no),
    UNIQUE KEY uk_parlay_idem (user_id, idempotent_key),
    KEY idx_parlay_user (user_id, status),
    KEY idx_parlay_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='串关主单';

-- ==================== 串关明细 ====================
CREATE TABLE IF NOT EXISTS sport_parlay_item (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    parlay_order_id     BIGINT          NOT NULL COMMENT '串关主单ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '串关注单号',
    leg_index           INT             NOT NULL DEFAULT 1 COMMENT '串关腿序号',
    match_id            BIGINT          NOT NULL COMMENT '赛事ID',
    odds_id             BIGINT          NOT NULL COMMENT '盘口ID',
    market_type         VARCHAR(32)     NOT NULL COMMENT '玩法类型：1X2/MONEYLINE/HANDICAP/OVER_UNDER',
    selection           VARCHAR(32)     NOT NULL COMMENT '投注选项：HOME/AWAY/DRAW/OVER/UNDER',
    handicap            DECIMAL(8,2)    DEFAULT NULL COMMENT '让球/大小分盘口值',
    odds_value          DECIMAL(8,4)    NOT NULL COMMENT '投注时赔率',
    odds_version        INT             NOT NULL COMMENT '赔率版本号',
    result              VARCHAR(16)     DEFAULT NULL COMMENT '赛果判定：WIN/LOSE/VOID/HALF_WIN/HALF_LOSE',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_parlay_item_order (parlay_order_id),
    KEY idx_parlay_item_match (match_id),
    KEY idx_parlay_item_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='串关明细';

-- ==================== 串关日报 ====================
CREATE TABLE IF NOT EXISTS sport_parlay_statistics (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注总额',
    payout_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '派彩总额',
    ggr                 DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '毛博彩收入GGR',
    order_count         INT             NOT NULL DEFAULT 0 COMMENT '注单数量',
    win_count           INT             NOT NULL DEFAULT 0 COMMENT '中奖注单数',
    max_win_amount      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '单注最高派彩',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_parlay_stat (tenant_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='串关日报';

-- ==================== 独赢日报 ====================
CREATE TABLE IF NOT EXISTS sport_moneyline_statistics (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注总额',
    payout_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '派彩总额',
    ggr                 DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '毛博彩收入GGR',
    order_count         INT             NOT NULL DEFAULT 0 COMMENT '注单数量',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_moneyline_stat (tenant_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='独赢日报';

-- ==================== 种子：独赢运动配置 ====================
INSERT INTO sport_moneyline_config (id, tenant_id, sport_type, draw_mode, enabled_pre_match, enabled_live, sort_order) VALUES
    (81001, 1, 'FOOTBALL',     'VOID_ON_DRAW', 1, 1, 1),
    (81002, 1, 'BASKETBALL',   'NONE',         1, 1, 2),
    (81003, 1, 'TENNIS',       'NONE',         1, 1, 3),
    (81004, 1, 'BASEBALL',     'NONE',         1, 1, 4),
    (81005, 1, 'AMERICAN_FB',  'NONE',         1, 1, 5),
    (81006, 1, 'ICE_HOCKEY',   'VOID_ON_DRAW', 1, 1, 6)
ON DUPLICATE KEY UPDATE draw_mode = VALUES(draw_mode);

-- ==================== 种子：串关配置 ====================
INSERT INTO sport_parlay_config (id, tenant_id, max_parlay_count, min_stake, max_stake, allow_same_match, odds_change_policy, enabled)
VALUES (82001, 1, 8, 10.0000, 50000.0000, 0, 'REQUIRE_RECONFIRM', 1)
ON DUPLICATE KEY UPDATE max_parlay_count = VALUES(max_parlay_count);

-- ==================== 种子：篮球独赢盘口（示例赛事 50002） ====================
INSERT INTO odds_info (id, match_id, market_type, bet_type, selection, handicap, odds, status, version)
SELECT 51001, 50002, 'MONEYLINE', 'PRE_MATCH', 'HOME', NULL, 1.7500, 1, 1
FROM DUAL WHERE EXISTS (SELECT 1 FROM match_info WHERE id = 50002)
ON DUPLICATE KEY UPDATE odds = VALUES(odds);

INSERT INTO odds_info (id, match_id, market_type, bet_type, selection, handicap, odds, status, version)
SELECT 51002, 50002, 'MONEYLINE', 'PRE_MATCH', 'AWAY', NULL, 2.1000, 1, 1
FROM DUAL WHERE EXISTS (SELECT 1 FROM match_info WHERE id = 50002)
ON DUPLICATE KEY UPDATE odds = VALUES(odds);

-- ==================== 种子：足球独赢（示例赛事 50001，和局退本二项盘） ====================
INSERT INTO odds_info (id, match_id, market_type, bet_type, selection, handicap, odds, status, version)
SELECT 51011, 50001, 'MONEYLINE', 'PRE_MATCH', 'HOME', NULL, 2.3000, 1, 1
FROM DUAL WHERE EXISTS (SELECT 1 FROM match_info WHERE id = 50001)
ON DUPLICATE KEY UPDATE odds = VALUES(odds);

INSERT INTO odds_info (id, match_id, market_type, bet_type, selection, handicap, odds, status, version)
SELECT 51012, 50001, 'MONEYLINE', 'PRE_MATCH', 'AWAY', NULL, 3.1000, 1, 1
FROM DUAL WHERE EXISTS (SELECT 1 FROM match_info WHERE id = 50001)
ON DUPLICATE KEY UPDATE odds = VALUES(odds);
