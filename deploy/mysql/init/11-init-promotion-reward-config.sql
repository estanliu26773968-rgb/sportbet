-- ==================== 推荐鼓励金多档位配置 ====================
USE sportbet;

CREATE TABLE IF NOT EXISTS promotion_reward_config (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    level_name          VARCHAR(64)     NOT NULL COMMENT '档位名称',
    required_referrals  INT             NOT NULL DEFAULT 0 COMMENT '推荐人数要求',
    required_turnover   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '单人流水要求',
    reward_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '奖励金额',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序(升序)',
    status              VARCHAR(16)     NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED|DISABLED',
    start_time          DATETIME        DEFAULT NULL COMMENT '活动开始时间',
    end_time            DATETIME        DEFAULT NULL COMMENT '活动结束时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_prc_status_sort (status, sort_order),
    KEY idx_prc_time (start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐鼓励金档位配置';

CREATE TABLE IF NOT EXISTS promotion_reward_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    config_id           BIGINT          NOT NULL COMMENT '档位配置ID',
    level_name          VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '档位名称快照',
    qualified_count     INT             NOT NULL DEFAULT 0 COMMENT '达标人数快照',
    total_turnover      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计流水快照',
    reward_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '奖励金额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW|APPROVED|REJECTED|ISSUED|EXPIRED',
    apply_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    review_time         DATETIME        DEFAULT NULL COMMENT '审核时间',
    issue_time          DATETIME        DEFAULT NULL COMMENT '发放时间',
    auditor_id          BIGINT          DEFAULT NULL COMMENT '审核员ID',
    auditor_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核员姓名',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_prr_user_config (user_id, config_id),
    KEY idx_prr_status (status, apply_time),
    KEY idx_prr_config (config_id, status),
    KEY idx_prr_user (user_id, apply_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐鼓励金领取记录';

-- 默认三档（与旧规则兼容并扩展）
INSERT INTO promotion_reward_config (id, level_name, required_referrals, required_turnover, reward_amount, sort_order, status, start_time, end_time, remark)
VALUES
    (110001, '档位1', 3, 300.0000, 50.0000, 1, 'ENABLED', '2026-01-01 00:00:00', '2026-12-31 23:59:59', '推荐3名直属会员，每人流水300，奖励50元'),
    (110002, '档位2', 5, 500.0000, 100.0000, 2, 'ENABLED', '2026-01-01 00:00:00', '2026-12-31 23:59:59', '推荐5名直属会员，每人流水500，奖励100元'),
    (110003, '档位3', 10, 1000.0000, 300.0000, 3, 'ENABLED', '2026-01-01 00:00:00', '2026-12-31 23:59:59', '推荐10名直属会员，每人流水1000，奖励300元')
ON DUPLICATE KEY UPDATE level_name = VALUES(level_name);
