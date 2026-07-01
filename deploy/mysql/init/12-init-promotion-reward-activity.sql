-- ==================== 推荐鼓励金运营级活动系统升级 ====================
-- 兼容已有 promotion_reward_config / promotion_reward_record
USE sportbet;

-- 1. 活动模板
CREATE TABLE IF NOT EXISTS promotion_reward_activity (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    activity_name       VARCHAR(128)    NOT NULL COMMENT '活动名称',
    activity_code       VARCHAR(64)     NOT NULL COMMENT '活动编码',
    start_time          DATETIME        NOT NULL COMMENT '开始时间',
    end_time            DATETIME        NOT NULL COMMENT '结束时间',
    status              VARCHAR(16)     NOT NULL DEFAULT 'ENABLED' COMMENT 'DRAFT|ENABLED|DISABLED|ENDED',
    join_condition      JSON            DEFAULT NULL COMMENT '参与条件JSON',
    auto_issue_enabled  TINYINT         NOT NULL DEFAULT 0 COMMENT '1=审核通过自动发放',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_pra_code (activity_code),
    KEY idx_pra_status_time (status, start_time, end_time),
    KEY idx_pra_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐鼓励金活动模板';

-- 2. 风控规则（每活动一条，activity_id=0 为全局默认）
CREATE TABLE IF NOT EXISTS promotion_reward_risk_rule (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    activity_id             BIGINT          NOT NULL DEFAULT 0 COMMENT '活动ID(0=全局默认)',
    same_ip_enabled         TINYINT         NOT NULL DEFAULT 1 COMMENT '同IP检测开关',
    same_ip_threshold       INT             NOT NULL DEFAULT 2 COMMENT '同IP关联账号阈值',
    same_device_enabled     TINYINT         NOT NULL DEFAULT 1 COMMENT '同设备检测开关',
    same_device_threshold   INT             NOT NULL DEFAULT 2 COMMENT '同设备关联账号阈值',
    same_bank_enabled       TINYINT         NOT NULL DEFAULT 1 COMMENT '同银行卡检测开关',
    same_bank_threshold     INT             NOT NULL DEFAULT 2 COMMENT '同银行卡关联账号阈值',
    same_realname_enabled   TINYINT         NOT NULL DEFAULT 1 COMMENT '同实名检测开关',
    same_realname_threshold INT             NOT NULL DEFAULT 2 COMMENT '同实名关联账号阈值',
    auto_block_enabled      TINYINT         NOT NULL DEFAULT 1 COMMENT '命中后自动拉黑禁止领取',
    create_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_prrr_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐鼓励金风控规则';

-- 3. 风控异常审核
CREATE TABLE IF NOT EXISTS promotion_reward_risk_record (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id                 BIGINT          NOT NULL COMMENT '用户ID',
    username                VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    activity_id             BIGINT          NOT NULL DEFAULT 0 COMMENT '活动ID',
    risk_type               VARCHAR(32)     NOT NULL DEFAULT '' COMMENT 'SAME_IP|SAME_DEVICE|SAME_BANK|SAME_REALNAME',
    risk_reason             VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '风控原因',
    related_account_count   INT             NOT NULL DEFAULT 0 COMMENT '关联账号数',
    device_count            INT             NOT NULL DEFAULT 0 COMMENT '关联设备数',
    ip_count                INT             NOT NULL DEFAULT 0 COMMENT '关联IP数',
    status                  VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|APPROVED|REJECTED|BLACKLISTED',
    source                  VARCHAR(16)     NOT NULL DEFAULT 'AUTO' COMMENT 'AUTO|MANUAL',
    auditor_id              BIGINT          DEFAULT NULL COMMENT '审核员ID',
    auditor_name            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核员姓名',
    review_time             DATETIME        DEFAULT NULL COMMENT '审核时间',
    remark                  VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注',
    create_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_prrisk_user (user_id, status),
    KEY idx_prrisk_activity (activity_id, status),
    KEY idx_prrisk_status (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐鼓励金风控审核';

-- 4. 领取黑名单
CREATE TABLE IF NOT EXISTS promotion_reward_blacklist (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    activity_id         BIGINT          NOT NULL DEFAULT 0 COMMENT '0=全部活动',
    reason              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '拉黑原因',
    operator_id         BIGINT          DEFAULT NULL COMMENT '操作员ID',
    operator_name       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '操作员姓名',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_prbl_user_activity (user_id, activity_id),
    KEY idx_prbl_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐鼓励金领取黑名单';

-- 5. 扩展现有档位表：关联活动（首次执行，重复执行请跳过本节）
ALTER TABLE promotion_reward_config
    ADD COLUMN activity_id BIGINT NOT NULL DEFAULT 0 COMMENT '活动模板ID' AFTER id;

ALTER TABLE promotion_reward_config
    ADD KEY idx_prc_activity (activity_id, sort_order);

-- 6. 扩展现有领取记录表：关联活动（首次执行，重复执行请跳过本节）
ALTER TABLE promotion_reward_record
    ADD COLUMN activity_id BIGINT NOT NULL DEFAULT 0 COMMENT '活动模板ID' AFTER config_id;

ALTER TABLE promotion_reward_record
    ADD KEY idx_prr_activity (activity_id, status);

-- 7. 迁移：创建默认活动并绑定已有三档
INSERT INTO promotion_reward_activity (id, activity_name, activity_code, start_time, end_time, status, join_condition, auto_issue_enabled, sort_order, remark)
VALUES (120000001, '默认推荐活动', 'DEFAULT_REFERRAL_2026', '2026-01-01 00:00:00', '2026-12-31 23:59:59', 'ENABLED',
        '{"minDirectMembers":0,"requireKyc":false,"allowedRoles":["USER","AGENT_LEVEL_1","AGENT_LEVEL_2"]}', 0, 1, '由原固定三档规则迁移')
ON DUPLICATE KEY UPDATE activity_name = VALUES(activity_name);

UPDATE promotion_reward_config SET activity_id = 120000001 WHERE activity_id = 0 OR activity_id IS NULL;

UPDATE promotion_reward_record r
    INNER JOIN promotion_reward_config c ON r.config_id = c.id
SET r.activity_id = c.activity_id
WHERE r.activity_id = 0 OR r.activity_id IS NULL;

-- 8. 默认风控规则
INSERT INTO promotion_reward_risk_rule (id, activity_id, same_ip_enabled, same_ip_threshold, same_device_enabled, same_device_threshold,
    same_bank_enabled, same_bank_threshold, same_realname_enabled, same_realname_threshold, auto_block_enabled)
VALUES
    (120100001, 0, 1, 2, 1, 2, 1, 2, 1, 2, 1),
    (120100002, 120000001, 1, 2, 1, 2, 1, 2, 1, 2, 1)
ON DUPLICATE KEY UPDATE same_ip_threshold = VALUES(same_ip_threshold);
