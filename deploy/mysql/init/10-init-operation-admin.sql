-- ==================== 运营后台模块 ====================
USE sportbet;

-- 1. 账变中心
CREATE TABLE IF NOT EXISTS account_change_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    change_no           VARCHAR(64)     NOT NULL COMMENT '账变单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    change_type         VARCHAR(32)     NOT NULL COMMENT 'RECHARGE|WITHDRAW|MANUAL_IN|MANUAL_OUT|SPORT_BET|...',
    change_status       VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS' COMMENT 'SUCCESS|PENDING|FAILED|CANCELLED',
    amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '变动金额',
    before_balance      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '变动前余额',
    after_balance       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '变动后余额',
    currency            VARCHAR(16)     NOT NULL DEFAULT 'CNY' COMMENT '币种',
    source_module       VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '来源模块',
    related_order_no    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联订单号',
    operator_id         BIGINT          DEFAULT NULL COMMENT '操作员ID',
    operator_name       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '操作员姓名',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_change_no (change_no),
    KEY idx_acl_user_time (user_id, created_at),
    KEY idx_acl_type (change_type, created_at),
    KEY idx_acl_order (related_order_no),
    KEY idx_acl_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账变记录';

-- 2. 用户行为审计
CREATE TABLE IF NOT EXISTS user_action_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    action_type         VARCHAR(32)     NOT NULL COMMENT 'LOGIN|LOGOUT|RECHARGE_APPLY|...',
    action_detail       VARCHAR(1024)   NOT NULL DEFAULT '' COMMENT '行为详情',
    ip                  VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '客户端IP',
    device              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '设备信息',
    user_agent          VARCHAR(512)    NOT NULL DEFAULT '' COMMENT 'User-Agent',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_ual_user_time (user_id, created_at),
    KEY idx_ual_type (action_type, created_at),
    KEY idx_ual_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户行为日志';

-- 3. 三方游戏注单
CREATE TABLE IF NOT EXISTS third_game_bet_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    game_platform       VARCHAR(32)     NOT NULL COMMENT 'PP|PG|CQ9|JDB|AG|BBIN|EVO|DG|WM|FISHING|CHESS',
    game_category       VARCHAR(32)     NOT NULL DEFAULT '' COMMENT 'SLOT|LIVE|FISHING|CHESS',
    game_name           VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '游戏名称',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注金额',
    valid_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '有效投注',
    win_loss_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '输赢金额',
    rebate_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '返水金额',
    order_status        VARCHAR(16)     NOT NULL DEFAULT 'SETTLED' COMMENT 'PENDING|SETTLED|CANCELLED',
    bet_time            DATETIME        NOT NULL COMMENT '投注时间',
    settle_time         DATETIME        DEFAULT NULL COMMENT '结算时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_tgbo_order (order_no),
    KEY idx_tgbo_user_time (user_id, bet_time),
    KEY idx_tgbo_platform (game_platform, bet_time),
    KEY idx_tgbo_status (order_status, bet_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='三方游戏注单';

-- 4. 推荐鼓励金
CREATE TABLE IF NOT EXISTS referral_reward_record (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id                 BIGINT          NOT NULL COMMENT '用户ID',
    username                VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    stat_month              CHAR(7)         NOT NULL COMMENT 'YYYY-MM',
    qualified_direct_count  INT             NOT NULL DEFAULT 0 COMMENT '达标直属人数',
    team_turnover           DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '团队流水',
    reward_amount           DECIMAL(18,4)   NOT NULL DEFAULT 50.0000 COMMENT '奖励金额',
    status                  VARCHAR(16)     NOT NULL DEFAULT 'PENDING_STAT' COMMENT 'PENDING_STAT|PENDING_AUDIT|PENDING_ISSUE|ISSUED|CANCELLED',
    auditor_id              BIGINT          DEFAULT NULL COMMENT '审核员ID',
    auditor_name            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核员姓名',
    audited_at              DATETIME        DEFAULT NULL COMMENT '审核时间',
    issuer_id               BIGINT          DEFAULT NULL COMMENT '发放员ID',
    issuer_name             VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '发放员姓名',
    issued_at               DATETIME        DEFAULT NULL COMMENT '发放时间',
    remark                  VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_rrr_user_month (user_id, stat_month),
    KEY idx_rrr_month_status (stat_month, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐鼓励金记录';

-- 5. 运营奖励发放记录
CREATE TABLE IF NOT EXISTS reward_issue_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    issue_no            VARCHAR(64)     NOT NULL COMMENT '发放单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    reward_type         VARCHAR(32)     NOT NULL COMMENT 'REFERRAL|ACTIVITY|REBATE|CHECKIN|COMMISSION',
    reward_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '奖励金额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'ISSUED' COMMENT 'PENDING|ISSUED|FAILED|CANCELLED',
    issuer_id           BIGINT          DEFAULT NULL COMMENT '发放员ID',
    issuer_name         VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '发放员姓名',
    related_order_no    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联订单号',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注',
    issued_at           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发放时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_rir_issue_no (issue_no),
    KEY idx_rir_user_time (user_id, issued_at),
    KEY idx_rir_type (reward_type, issued_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运营奖励发放记录';

-- 演示种子
INSERT INTO account_change_log (id, change_no, user_id, username, change_type, change_status, amount, before_balance, after_balance, currency, source_module, related_order_no, operator_name, remark, created_at)
VALUES
    (930001, 'ACL20260611001', 2063864262807384065, 'test001', 'RECHARGE', 'SUCCESS', 1000.0000, 3289.3100, 4289.3100, 'CNY', 'PAYMENT', 'RC20260611001', 'system', '银行卡充值', NOW() - INTERVAL 2 HOUR),
    (930002, 'ACL20260611002', 2063864262807384065, 'test001', 'SPORT_BET', 'SUCCESS', -100.0000, 4289.3100, 4189.3100, 'CNY', 'SPORTSBOOK', 'SB20260611001', 'system', '体育下注', NOW() - INTERVAL 1 HOUR),
    (930003, 'ACL20260611003', 2063864262807384065, 'test001', 'ACTIVITY_REWARD', 'SUCCESS', 50.0000, 4189.3100, 4239.3100, 'CNY', 'ACTIVITY', 'ACT20260611001', 'operator001', '签到奖励', NOW() - INTERVAL 30 MINUTE)
ON DUPLICATE KEY UPDATE amount = VALUES(amount);

INSERT INTO user_action_log (id, user_id, username, action_type, action_detail, ip, device, created_at)
VALUES
    (931001, 2063864262807384065, 'test001', 'LOGIN', '用户登录成功', '127.0.0.1', 'Chrome/Windows', NOW() - INTERVAL 3 HOUR),
    (931002, 2063864262807384065, 'test001', 'BET', '体育投注 SB20260611001 金额100', '127.0.0.1', 'Chrome/Windows', NOW() - INTERVAL 1 HOUR),
    (931003, 2063864262807384065, 'test001', 'CLAIM_REWARD', '领取签到奖励 50元', '127.0.0.1', 'Chrome/Windows', NOW() - INTERVAL 30 MINUTE)
ON DUPLICATE KEY UPDATE action_detail = VALUES(action_detail);

INSERT INTO third_game_bet_order (id, order_no, user_id, username, game_platform, game_category, game_name, bet_amount, valid_bet_amount, win_loss_amount, rebate_amount, order_status, bet_time, settle_time)
VALUES
    (932001, 'TG20260611001', 2063864262807384065, 'test001', 'PG', 'SLOT', 'Fortune Tiger', 200.0000, 200.0000, 80.0000, 2.4000, 'SETTLED', NOW() - INTERVAL 2 HOUR, NOW() - INTERVAL 2 HOUR),
    (932002, 'TG20260611002', 2063864262807384065, 'test001', 'PP', 'SLOT', 'Sweet Bonanza', 100.0000, 100.0000, -50.0000, 1.2000, 'SETTLED', NOW() - INTERVAL 1 HOUR, NOW() - INTERVAL 1 HOUR),
    (932003, 'TG20260611003', 2063864262807384065, 'test001', 'AG', 'LIVE', 'AG Baccarat', 500.0000, 500.0000, -120.0000, 3.0000, 'SETTLED', NOW() - INTERVAL 30 MINUTE, NOW() - INTERVAL 25 MINUTE),
    (932004, 'TG20260611004', 2063864262807384065, 'test001', 'EVO', 'LIVE', 'Lightning Baccarat', 300.0000, 300.0000, 150.0000, 1.8000, 'SETTLED', NOW() - INTERVAL 20 MINUTE, NOW() - INTERVAL 15 MINUTE)
ON DUPLICATE KEY UPDATE bet_amount = VALUES(bet_amount);

INSERT INTO referral_reward_record (id, user_id, username, stat_month, qualified_direct_count, team_turnover, reward_amount, status, created_at)
VALUES
    (933001, 2063864262807384065, 'test001', '2026-05', 3, 1250.0000, 50.0000, 'ISSUED', '2026-06-01 10:00:00'),
    (933002, 2063864262807384065, 'test001', '2026-06', 2, 680.0000, 50.0000, 'PENDING_AUDIT', NOW())
ON DUPLICATE KEY UPDATE qualified_direct_count = VALUES(qualified_direct_count);

INSERT INTO reward_issue_record (id, issue_no, user_id, username, reward_type, reward_amount, status, issuer_name, related_order_no, remark, issued_at)
VALUES
    (934001, 'RIR20260601001', 2063864262807384065, 'test001', 'REFERRAL', 50.0000, 'ISSUED', 'operator001', '933001', '2026-05推荐鼓励金', '2026-06-01 10:30:00'),
    (934002, 'RIR20260611001', 2063864262807384065, 'test001', 'CHECKIN', 10.0000, 'ISSUED', 'system', 'ACT20260611001', '每日签到', NOW() - INTERVAL 1 DAY),
    (934003, 'RIR20260611002', 2063864262807384065, 'test001', 'REBATE', 12.5000, 'ISSUED', 'system', 'RB20260611001', '体育返水', NOW() - INTERVAL 12 HOUR)
ON DUPLICATE KEY UPDATE reward_amount = VALUES(reward_amount);
