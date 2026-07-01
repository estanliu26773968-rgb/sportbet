-- ==================== VIP会员成长体系 ====================
USE sportbet;

-- 1. VIP等级配置
CREATE TABLE IF NOT EXISTS vip_level (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    level_code          VARCHAR(16)     NOT NULL COMMENT 'VIP0|VIP1|...|VIP10',
    level_name          VARCHAR(64)     NOT NULL COMMENT '等级名称',
    level_rank          INT             NOT NULL DEFAULT 0 COMMENT '等级排序 0=VIP0',
    required_growth     BIGINT          NOT NULL DEFAULT 0 COMMENT '升级所需成长值',
    upgrade_bonus       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '升级礼金',
    weekly_bonus        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '周礼金',
    monthly_bonus       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '月礼金',
    birthday_bonus      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '生日礼金',
    rescue_bonus        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '救援金',
    status              VARCHAR(16)     NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED|DISABLED',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序序号',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_vl_code (level_code),
    KEY idx_vl_status (status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VIP等级配置';

-- 2. VIP权益配置（每等级一条）
CREATE TABLE IF NOT EXISTS vip_privilege (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    level_id            BIGINT          NOT NULL COMMENT '关联vip_level.id',
    level_code          VARCHAR(16)     NOT NULL DEFAULT '' COMMENT 'VIP等级编码',
    withdraw_count_daily INT            NOT NULL DEFAULT 3 COMMENT '每日提现次数',
    withdraw_amount_limit DECIMAL(18,4)  NOT NULL DEFAULT 50000.0000 COMMENT '单笔提现额度',
    dedicated_cs        TINYINT         NOT NULL DEFAULT 0 COMMENT '1=专属客服',
    activity_eligible   TINYINT         NOT NULL DEFAULT 1 COMMENT '1=活动资格',
    rebate_bonus_rate   DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '返水比例加成',
    icon_url            VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '权益图标URL',
    privilege_desc      VARCHAR(1024)   NOT NULL DEFAULT '' COMMENT '权益描述JSON或文本',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_vp_level (level_id),
    KEY idx_vp_code (level_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VIP等级权益';

-- 3. 成长值规则配置
CREATE TABLE IF NOT EXISTS vip_growth_config (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    source_type         VARCHAR(32)     NOT NULL COMMENT 'RECHARGE|BET|VALID_BET|ACTIVITY',
    source_name         VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '来源名称',
    amount_per_unit     DECIMAL(18,4)   NOT NULL DEFAULT 100.0000 COMMENT '每多少金额',
    growth_per_unit     DECIMAL(18,4)   NOT NULL DEFAULT 1.0000 COMMENT '获得成长值',
    status              VARCHAR(16)     NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED|DISABLED',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序序号',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_vgc_source (source_type),
    KEY idx_vgc_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VIP成长值规则';

-- 4. 用户VIP状态
CREATE TABLE IF NOT EXISTS vip_user (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    level_code          VARCHAR(16)     NOT NULL DEFAULT 'VIP0' COMMENT 'VIP等级编码',
    level_rank          INT             NOT NULL DEFAULT 0 COMMENT '等级排序',
    total_growth        BIGINT          NOT NULL DEFAULT 0 COMMENT '累计成长值',
    last_level_up_time  DATETIME        DEFAULT NULL COMMENT '最近升级时间',
    claim_blocked       TINYINT         NOT NULL DEFAULT 0 COMMENT '1=风控限制领取',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_vu_user (user_id),
    KEY idx_vu_level (level_code, total_growth)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户VIP状态';

-- 5. 成长值记录
CREATE TABLE IF NOT EXISTS vip_growth_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    record_no           VARCHAR(32)     NOT NULL COMMENT '记录单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    source_type         VARCHAR(32)     NOT NULL COMMENT 'RECHARGE|BET|VALID_BET|ACTIVITY|MANUAL',
    source_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '来源金额',
    growth_value        BIGINT          NOT NULL DEFAULT 0 COMMENT '获得成长值',
    before_growth       BIGINT          NOT NULL DEFAULT 0 COMMENT '变更前成长值',
    after_growth        BIGINT          NOT NULL DEFAULT 0 COMMENT '变更后成长值',
    before_level        VARCHAR(16)     NOT NULL DEFAULT '' COMMENT '变更前等级',
    after_level         VARCHAR(16)     NOT NULL DEFAULT '' COMMENT '变更后等级',
    related_order_no    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联订单号',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_vgr_no (record_no),
    KEY idx_vgr_user_date (user_id, stat_date),
    KEY idx_vgr_source (source_type, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VIP成长值记录';

-- 6. VIP礼金记录
CREATE TABLE IF NOT EXISTS vip_reward_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    record_no           VARCHAR(32)     NOT NULL COMMENT '记录单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    level_code          VARCHAR(16)     NOT NULL DEFAULT '' COMMENT 'VIP等级编码',
    reward_type         VARCHAR(32)     NOT NULL COMMENT 'UPGRADE|WEEKLY|MONTHLY|BIRTHDAY|RESCUE',
    reward_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '礼金金额',
    reward_period       VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '周期标识 如2026-W23',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING_CLAIM' COMMENT 'PENDING_CLAIM|CLAIMED|ISSUED|REJECTED|EXPIRED',
    claim_time          DATETIME        DEFAULT NULL COMMENT '领取时间',
    issue_time          DATETIME        DEFAULT NULL COMMENT '发放时间',
    issuer_id           BIGINT          DEFAULT NULL COMMENT '发放人ID',
    issuer_name         VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '发放人姓名',
    risk_status         VARCHAR(16)     NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL|BLOCKED|REVIEW',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_vrr_no (record_no),
    UNIQUE KEY uk_vrr_user_type_period (user_id, reward_type, reward_period),
    KEY idx_vrr_status (status, reward_type),
    KEY idx_vrr_user (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VIP礼金记录';

-- 7. VIP风控记录
CREATE TABLE IF NOT EXISTS vip_risk_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    risk_type           VARCHAR(32)     NOT NULL COMMENT 'SAME_IP|SAME_DEVICE|ARBITRAGE|ABNORMAL_BET',
    risk_reason         VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '风控原因',
    related_count       INT             NOT NULL DEFAULT 0 COMMENT '关联账号数量',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|APPROVED|REJECTED|BLACKLISTED',
    auditor_id          BIGINT          DEFAULT NULL COMMENT '审核人ID',
    auditor_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核人姓名',
    review_time         DATETIME        DEFAULT NULL COMMENT '审核时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_vrrisk_user (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='VIP风控记录';

-- 默认成长值规则
INSERT INTO vip_growth_config (id, source_type, source_name, amount_per_unit, growth_per_unit, sort_order, remark)
VALUES
    (140001, 'RECHARGE', '充值', 100.0000, 10.0000, 1, '充值100元=10成长值'),
    (140002, 'BET', '投注', 100.0000, 0.5000, 2, '投注100元=0.5成长值'),
    (140003, 'VALID_BET', '有效投注', 100.0000, 1.0000, 3, '有效投注100元=1成长值'),
    (140004, 'ACTIVITY', '活动奖励', 100.0000, 5.0000, 4, '活动奖励100元=5成长值')
ON DUPLICATE KEY UPDATE source_name = VALUES(source_name);

-- 默认VIP等级 VIP0-VIP10
INSERT INTO vip_level (id, level_code, level_name, level_rank, required_growth, upgrade_bonus, weekly_bonus, monthly_bonus, birthday_bonus, rescue_bonus, sort_order, remark)
VALUES
    (140101, 'VIP0', '普通会员', 0, 0, 0, 0, 0, 0, 0, 0, '注册默认等级'),
    (140102, 'VIP1', '青铜会员', 1, 100, 18, 8, 28, 88, 50, 1, ''),
    (140103, 'VIP2', '白银会员', 2, 500, 38, 18, 58, 128, 100, 2, ''),
    (140104, 'VIP3', '黄金会员', 3, 1000, 68, 28, 88, 188, 200, 3, ''),
    (140105, 'VIP4', '铂金会员', 4, 3000, 128, 48, 168, 288, 300, 4, ''),
    (140106, 'VIP5', '钻石会员', 5, 6000, 228, 68, 288, 388, 500, 5, ''),
    (140107, 'VIP6', '星耀会员', 6, 12000, 388, 98, 488, 588, 800, 6, ''),
    (140108, 'VIP7', '王者会员', 7, 25000, 588, 128, 688, 888, 1200, 7, ''),
    (140109, 'VIP8', '至尊会员', 8, 50000, 888, 188, 988, 1288, 2000, 8, ''),
    (140110, 'VIP9', '传奇会员', 9, 100000, 1288, 288, 1688, 1888, 3000, 9, ''),
    (140111, 'VIP10', '荣耀会员', 10, 200000, 2888, 588, 3888, 3888, 5000, 10, '')
ON DUPLICATE KEY UPDATE level_name = VALUES(level_name);

-- 默认权益
INSERT INTO vip_privilege (id, level_id, level_code, withdraw_count_daily, withdraw_amount_limit, dedicated_cs, activity_eligible, rebate_bonus_rate, privilege_desc)
VALUES
    (140201, 140101, 'VIP0', 3, 50000, 0, 1, 0.0000, '基础提现额度'),
    (140202, 140102, 'VIP1', 3, 80000, 0, 1, 0.0010, '返水+0.1%'),
    (140203, 140103, 'VIP2', 4, 100000, 0, 1, 0.0020, '返水+0.2%'),
    (140204, 140104, 'VIP3', 4, 150000, 0, 1, 0.0030, '返水+0.3%'),
    (140205, 140105, 'VIP4', 5, 200000, 0, 1, 0.0040, '返水+0.4%'),
    (140206, 140106, 'VIP5', 5, 300000, 1, 1, 0.0050, '专属客服+返水+0.5%'),
    (140207, 140107, 'VIP6', 6, 400000, 1, 1, 0.0060, '专属客服+返水+0.6%'),
    (140208, 140108, 'VIP7', 6, 500000, 1, 1, 0.0070, '专属客服+返水+0.7%'),
    (140209, 140109, 'VIP8', 8, 800000, 1, 1, 0.0080, '专属客服+返水+0.8%'),
    (140210, 140110, 'VIP9', 8, 1000000, 1, 1, 0.0090, '专属客服+返水+0.9%'),
    (140211, 140111, 'VIP10', 10, 2000000, 1, 1, 0.0100, '专属客服+返水+1.0%')
ON DUPLICATE KEY UPDATE privilege_desc = VALUES(privilege_desc);
