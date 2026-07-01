-- ==================== 个人报表模块 ====================
USE sportbet;

-- 1. 返水报表（按用户 + 产品 + 统计日）
CREATE TABLE IF NOT EXISTS rebate_report (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '所属用户',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    product_type        VARCHAR(32)     NOT NULL COMMENT 'SPORTS|LOTTERY|LIVE|SLOT|CHESS|FISHING',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注金额',
    valid_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '有效投注',
    rebate_rate         DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '返水比例',
    rebate_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '应返水',
    paid_rebate         DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '已发放',
    pending_rebate      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '待发放',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_rebate_user_date_product (user_id, stat_date, product_type),
    KEY idx_rebate_user_date (user_id, stat_date),
    KEY idx_rebate_user_product (user_id, product_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户返水报表';

-- 2. 活跃会员报表（直属一级下级，按日）
CREATE TABLE IF NOT EXISTS active_member_report (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '代理/上级用户ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    new_member_count    INT             NOT NULL DEFAULT 0 COMMENT '新增会员',
    active_member_count INT             NOT NULL DEFAULT 0 COMMENT '活跃会员',
    first_deposit_count INT             NOT NULL DEFAULT 0 COMMENT '首充人数',
    bet_member_count    INT             NOT NULL DEFAULT 0 COMMENT '投注人数',
    deposit_member_count INT            NOT NULL DEFAULT 0 COMMENT '充值人数',
    total_deposit       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '总充值',
    total_withdraw      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '总提现',
    total_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '总投注',
    total_win_loss      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '总输赢',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_active_user_date (user_id, stat_date),
    KEY idx_active_user_date (user_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活跃会员报表(直属一级)';

-- 3. 第三方游戏报表明细
CREATE TABLE IF NOT EXISTS third_party_game_report (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '所属用户',
    game_platform       VARCHAR(32)     NOT NULL COMMENT 'EVOLUTION|PRAGMATIC|PG|JDB|CQ9|AG|BBIN',
    game_category       VARCHAR(32)     NOT NULL COMMENT 'LIVE|SLOT|CHESS|FISHING|LOTTERY',
    game_name           VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '游戏名称',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注金额',
    valid_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '有效投注',
    win_loss_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '输赢金额',
    rebate_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '返水金额',
    order_status        VARCHAR(32)     NOT NULL DEFAULT 'SETTLED' COMMENT 'PENDING|SETTLED|CANCELLED',
    game_time           DATETIME        NOT NULL COMMENT '游戏时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_tp_order (user_id, order_no),
    KEY idx_tp_user_time (user_id, game_time),
    KEY idx_tp_user_platform (user_id, game_platform),
    KEY idx_tp_user_category (user_id, game_category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='第三方游戏报表';

-- 演示种子（user_id=90001 代理测试账号）
INSERT INTO rebate_report (id, user_id, stat_date, product_type, bet_amount, valid_bet_amount, rebate_rate, rebate_amount, paid_rebate, pending_rebate)
VALUES
    (800001, 90001, CURDATE(), 'SPORTS', 12000.0000, 11500.0000, 0.0080, 92.0000, 80.0000, 12.0000),
    (800002, 90001, CURDATE(), 'LOTTERY', 3000.0000, 3000.0000, 0.0100, 30.0000, 30.0000, 0.0000),
    (800003, 90001, CURDATE(), 'LIVE', 8000.0000, 7800.0000, 0.0060, 46.8000, 40.0000, 6.8000),
    (800004, 90001, CURDATE(), 'SLOT', 5000.0000, 5000.0000, 0.0120, 60.0000, 50.0000, 10.0000),
    (800005, 90001, CURDATE(), 'CHESS', 2000.0000, 2000.0000, 0.0050, 10.0000, 10.0000, 0.0000),
    (800006, 90001, CURDATE(), 'FISHING', 1500.0000, 1500.0000, 0.0070, 10.5000, 8.0000, 2.5000)
ON DUPLICATE KEY UPDATE bet_amount = VALUES(bet_amount);

INSERT INTO active_member_report (id, user_id, stat_date, new_member_count, active_member_count, first_deposit_count, bet_member_count, deposit_member_count, total_deposit, total_withdraw, total_bet_amount, total_win_loss)
VALUES
    (810001, 90001, CURDATE(), 3, 12, 2, 8, 5, 25000.0000, 8000.0000, 45000.0000, -3200.0000),
    (810002, 90001, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 1, 9, 1, 6, 4, 18000.0000, 5000.0000, 32000.0000, 1500.0000)
ON DUPLICATE KEY UPDATE active_member_count = VALUES(active_member_count);

INSERT INTO third_party_game_report (id, user_id, game_platform, game_category, game_name, order_no, bet_amount, valid_bet_amount, win_loss_amount, rebate_amount, order_status, game_time)
VALUES
    (820001, 90001, 'EVOLUTION', 'LIVE', 'Lightning Baccarat', 'TP20260611001', 500.0000, 500.0000, 120.0000, 3.0000, 'SETTLED', NOW()),
    (820002, 90001, 'PRAGMATIC', 'SLOT', 'Sweet Bonanza', 'TP20260611002', 200.0000, 200.0000, -80.0000, 2.4000, 'SETTLED', NOW()),
    (820003, 90001, 'PG', 'SLOT', 'Fortune Tiger', 'TP20260611003', 100.0000, 100.0000, 50.0000, 1.2000, 'SETTLED', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
    (820004, 90001, 'AG', 'LIVE', 'AG Baccarat', 'TP20260611004', 1000.0000, 980.0000, -200.0000, 5.8800, 'SETTLED', DATE_SUB(NOW(), INTERVAL 1 DAY))
ON DUPLICATE KEY UPDATE bet_amount = VALUES(bet_amount);

-- 演示种子（test001 普通用户，按用户名动态关联）
INSERT INTO rebate_report (id, user_id, stat_date, product_type, bet_amount, valid_bet_amount, rebate_rate, rebate_amount, paid_rebate, pending_rebate)
SELECT 800101, u.id, CURDATE(), 'SPORTS', 5000.0000, 4800.0000, 0.0080, 38.4000, 30.0000, 8.4000
FROM users u WHERE u.username = 'test001' LIMIT 1
ON DUPLICATE KEY UPDATE bet_amount = VALUES(bet_amount);

INSERT INTO third_party_game_report (id, user_id, game_platform, game_category, game_name, order_no, bet_amount, valid_bet_amount, win_loss_amount, rebate_amount, order_status, game_time)
SELECT 820101, u.id, 'EVOLUTION', 'LIVE', 'Test Baccarat', 'TPTEST001', 300.0000, 300.0000, 50.0000, 1.8000, 'SETTLED', NOW()
FROM users u WHERE u.username = 'test001' LIMIT 1
ON DUPLICATE KEY UPDATE bet_amount = VALUES(bet_amount);
