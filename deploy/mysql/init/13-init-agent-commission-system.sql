-- ==================== 代理佣金结算系统 ====================
USE sportbet;

-- 1. 代理等级配置
CREATE TABLE IF NOT EXISTS agent_level (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    level_code          VARCHAR(32)     NOT NULL COMMENT 'NORMAL|ADVANCED|SUPER|PARTNER',
    level_name          VARCHAR(64)     NOT NULL COMMENT '等级名称',
    level_rank          INT             NOT NULL DEFAULT 0 COMMENT '等级排序',
    sports_rate         DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '体育佣金比例',
    lottery_rate        DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '彩票佣金比例',
    live_rate           DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '真人佣金比例',
    slot_rate           DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '电子佣金比例',
    chess_rate          DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '棋牌佣金比例',
    status              VARCHAR(16)     NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED|DISABLED',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序序号',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_al_code (level_code),
    KEY idx_al_status (status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理等级配置';

-- 2. 佣金全局配置
CREATE TABLE IF NOT EXISTS agent_commission_config (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    config_name         VARCHAR(64)     NOT NULL DEFAULT '默认佣金规则' COMMENT '配置名称',
    calc_mode           VARCHAR(16)     NOT NULL DEFAULT 'VALID_BET' COMMENT 'VALID_BET|NET_LOSS|MIXED',
    valid_bet_weight    DECIMAL(8,4)    NOT NULL DEFAULT 1.0000 COMMENT '混合模式-有效投注权重',
    net_loss_weight     DECIMAL(8,4)    NOT NULL DEFAULT 1.0000 COMMENT '混合模式-净亏损权重',
    settle_cycle        VARCHAR(16)     NOT NULL DEFAULT 'DAILY' COMMENT 'DAILY|WEEKLY|MONTHLY',
    max_agent_levels    INT             NOT NULL DEFAULT 3 COMMENT '0=无限层级',
    auto_issue_enabled  TINYINT         NOT NULL DEFAULT 0 COMMENT '1=审核后自动发放',
    status              VARCHAR(16)     NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED|DISABLED',
    effective_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生效时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_acc_status (status, effective_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理佣金全局配置';

-- 3. 佣金结算记录（周期汇总）
CREATE TABLE IF NOT EXISTS agent_commission_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    record_no           VARCHAR(32)     NOT NULL COMMENT '结算单号',
    agent_id            BIGINT          NOT NULL COMMENT '代理ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    level_code          VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '代理等级编码',
    settle_period       VARCHAR(16)     NOT NULL COMMENT '结算周期标识',
    settle_cycle        VARCHAR(16)     NOT NULL DEFAULT 'DAILY' COMMENT '结算周期 DAILY|WEEKLY|MONTHLY',
    game_category       VARCHAR(16)     NOT NULL DEFAULT 'ALL' COMMENT 'SPORTS|LOTTERY|LIVE|SLOT|CHESS|ALL',
    valid_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '有效投注金额',
    net_loss_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '净亏损金额',
    commission_rate     DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '佣金比例',
    commission_amount   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '佣金金额',
    calc_mode           VARCHAR(16)     NOT NULL DEFAULT 'VALID_BET' COMMENT '计算模式 VALID_BET|NET_LOSS|MIXED',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING_SETTLE' COMMENT 'PENDING_SETTLE|PENDING_AUDIT|PENDING_ISSUE|ISSUED|REJECTED',
    apply_time          DATETIME        DEFAULT NULL COMMENT '申请时间',
    review_time         DATETIME        DEFAULT NULL COMMENT '审核时间',
    issue_time          DATETIME        DEFAULT NULL COMMENT '发放时间',
    auditor_id          BIGINT          DEFAULT NULL COMMENT '审核人ID',
    auditor_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核人姓名',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_acr_no (record_no),
    UNIQUE KEY uk_acr_agent_period_cat (agent_id, settle_period, game_category),
    KEY idx_acr_status (status, settle_period),
    KEY idx_acr_user (user_id, settle_period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理佣金结算记录';

-- 4. 团队统计
CREATE TABLE IF NOT EXISTS agent_team_statistics (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    agent_id            BIGINT          NOT NULL COMMENT '代理ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    direct_count        INT             NOT NULL DEFAULT 0 COMMENT '直属下级人数',
    team_count          INT             NOT NULL DEFAULT 0 COMMENT '团队总人数',
    today_new           INT             NOT NULL DEFAULT 0 COMMENT '当日新增人数',
    active_count        INT             NOT NULL DEFAULT 0 COMMENT '活跃人数',
    total_recharge      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计充值金额',
    total_withdraw      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计提现金额',
    total_bet           DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计投注金额',
    total_win_loss      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计输赢金额',
    total_commission    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计佣金金额',
    pending_commission  DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '待结算佣金',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_ats_agent_date (agent_id, stat_date),
    KEY idx_ats_user (user_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理团队统计';

-- 5. 佣金审核
CREATE TABLE IF NOT EXISTS agent_commission_audit (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    record_id           BIGINT          NOT NULL COMMENT '结算记录ID',
    record_no           VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '结算单号',
    agent_id            BIGINT          NOT NULL COMMENT '代理ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    level_code          VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '代理等级编码',
    settle_period       VARCHAR(16)     NOT NULL DEFAULT '' COMMENT '结算周期标识',
    commission_amount   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '佣金金额',
    audit_status        VARCHAR(16)     NOT NULL DEFAULT 'PENDING_AUDIT' COMMENT 'PENDING_AUDIT|PENDING_ISSUE|ISSUED|REJECTED',
    auditor_id          BIGINT          DEFAULT NULL COMMENT '审核人ID',
    auditor_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核人姓名',
    issuer_id           BIGINT          DEFAULT NULL COMMENT '发放人ID',
    issuer_name         VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '发放人姓名',
    audit_time          DATETIME        DEFAULT NULL COMMENT '审核时间',
    issue_time          DATETIME        DEFAULT NULL COMMENT '发放时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_aca_record (record_id),
    KEY idx_aca_status (audit_status, create_time),
    KEY idx_aca_agent (agent_id, audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理佣金审核';

-- 6. 佣金风控
CREATE TABLE IF NOT EXISTS agent_commission_risk (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    agent_id            BIGINT          NOT NULL COMMENT '代理ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    risk_type           VARCHAR(32)     NOT NULL DEFAULT '' COMMENT 'REBATE_ABUSE|HEDGE_BET|LINKED_ACCOUNT|ABNORMAL_TURNOVER',
    risk_reason         VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '风控原因',
    related_count       INT             NOT NULL DEFAULT 0 COMMENT '关联账号数量',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|APPROVED|REJECTED|BLACKLISTED',
    auditor_id          BIGINT          DEFAULT NULL COMMENT '审核人ID',
    auditor_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核人姓名',
    review_time         DATETIME        DEFAULT NULL COMMENT '审核时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_acrisk_agent (agent_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理佣金风控';

-- 默认等级
INSERT INTO agent_level (id, level_code, level_name, level_rank, sports_rate, lottery_rate, live_rate, slot_rate, chess_rate, sort_order, remark)
VALUES
    (130001, 'NORMAL', '普通代理', 1, 0.0030, 0.0040, 0.0050, 0.0060, 0.0040, 1, '普通代理默认比例'),
    (130002, 'ADVANCED', '高级代理', 2, 0.0040, 0.0050, 0.0060, 0.0070, 0.0050, 2, '高级代理默认比例'),
    (130003, 'SUPER', '超级代理', 3, 0.0050, 0.0060, 0.0070, 0.0080, 0.0060, 3, '超级代理默认比例'),
    (130004, 'PARTNER', '合伙人', 4, 0.0060, 0.0070, 0.0080, 0.0100, 0.0070, 4, '合伙人默认比例')
ON DUPLICATE KEY UPDATE level_name = VALUES(level_name);

-- 默认全局配置
INSERT INTO agent_commission_config (id, config_name, calc_mode, valid_bet_weight, net_loss_weight, settle_cycle, max_agent_levels, auto_issue_enabled, status, effective_time, remark)
VALUES (130100001, '默认佣金规则', 'MIXED', 0.6000, 0.4000, 'DAILY', 3, 0, 'ENABLED', '2026-01-01 00:00:00', '有效投注+净亏损混合模式，每日结算')
ON DUPLICATE KEY UPDATE config_name = VALUES(config_name);

-- 关联已有代理等级（agent_info.agent_level 字符串映射）
UPDATE agent_info SET agent_level = 'ADVANCED' WHERE id = 10001 AND agent_level = 'AGENT_LEVEL_1';
UPDATE agent_info SET agent_level = 'NORMAL' WHERE id = 10002 AND agent_level = 'AGENT_LEVEL_2';
