-- ==================== 数据驾驶舱 ====================
USE sportbet;

-- 1. 实时指标快照（Redis 为主，DB 定期落库）
CREATE TABLE IF NOT EXISTS dashboard_realtime_metrics (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    snapshot_time       DATETIME        NOT NULL COMMENT '快照时间',
    online_users        INT             NOT NULL DEFAULT 0 COMMENT '在线用户数',
    new_users_today     INT             NOT NULL DEFAULT 0 COMMENT '今日新增用户',
    login_users_today   INT             NOT NULL DEFAULT 0 COMMENT '今日登录用户',
    active_users_today  INT             NOT NULL DEFAULT 0 COMMENT '今日活跃用户',
    first_recharge_today INT            NOT NULL DEFAULT 0 COMMENT '今日首充用户',
    recharge_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '充值金额',
    withdraw_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '提现金额',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注金额',
    valid_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '有效投注金额',
    win_loss_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '会员输赢金额',
    ggr_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT 'GGR金额',
    net_profit          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '净利润',
    metrics_json        JSON            DEFAULT NULL COMMENT '扩展指标JSON',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_drm_time (snapshot_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='驾驶舱实时指标';

-- 2. 每日快照
CREATE TABLE IF NOT EXISTS dashboard_daily_snapshot (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    new_users           INT             NOT NULL DEFAULT 0 COMMENT '新增用户数',
    login_users         INT             NOT NULL DEFAULT 0 COMMENT '登录用户数',
    active_users        INT             NOT NULL DEFAULT 0 COMMENT '活跃用户数',
    first_recharge_users INT            NOT NULL DEFAULT 0 COMMENT '首充用户数',
    recharge_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '充值金额',
    withdraw_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '提现金额',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注金额',
    valid_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '有效投注金额',
    win_loss_amount     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '会员输赢金额',
    ggr_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT 'GGR金额',
    net_profit          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '净利润',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_dds_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='驾驶舱每日快照';

-- 3. 产品线指标
CREATE TABLE IF NOT EXISTS dashboard_product_metrics (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    product_type        VARCHAR(32)     NOT NULL COMMENT 'SPORT|LOTTERY|PG|PP|AG|CQ9|JDB|LIVE|SLOT',
    bet_count           INT             NOT NULL DEFAULT 0 COMMENT '注单数量',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注金额',
    payout_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '派彩金额',
    ggr_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT 'GGR金额',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_dpm_date_type (stat_date, product_type),
    KEY idx_dpm_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品线指标';

-- 4. 风控快照
CREATE TABLE IF NOT EXISTS dashboard_risk_snapshot (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    risk_user_count     INT             NOT NULL DEFAULT 0 COMMENT '风控用户数',
    frozen_user_count   INT             NOT NULL DEFAULT 0 COMMENT '冻结用户数',
    abnormal_tx_count   INT             NOT NULL DEFAULT 0 COMMENT '异常交易数',
    large_tx_count      INT             NOT NULL DEFAULT 0 COMMENT '大额交易数',
    arbitrage_count     INT             NOT NULL DEFAULT 0 COMMENT '套利行为数',
    score_safe          INT             NOT NULL DEFAULT 0 COMMENT '0-30',
    score_low           INT             NOT NULL DEFAULT 0 COMMENT '30-60',
    score_mid           INT             NOT NULL DEFAULT 0 COMMENT '60-80',
    score_high          INT             NOT NULL DEFAULT 0 COMMENT '80-100',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_drs_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控快照';

-- 5. 资金流快照
CREATE TABLE IF NOT EXISTS dashboard_financial_snapshot (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    recharge_inflow     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '充值流入',
    withdraw_outflow    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '提现流出',
    third_transfer_in   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '三方转入',
    third_transfer_out  DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '三方转出',
    commission_out      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '佣金支出',
    vip_reward_out      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT 'VIP礼金支出',
    activity_reward_out DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '活动奖励支出',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_dfs_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资金流快照';
