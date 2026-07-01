-- ==================== 财务中心 ====================
USE sportbet;

-- 1. 充值审核
CREATE TABLE IF NOT EXISTS finance_recharge_audit (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    audit_no            VARCHAR(32)     NOT NULL COMMENT '审核单号',
    order_no            VARCHAR(64)     NOT NULL COMMENT '充值订单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '申请充值金额',
    actual_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '实际到账金额',
    pay_method          VARCHAR(32)     NOT NULL DEFAULT 'BANK' COMMENT 'BANK|USDT|THIRD_PARTY',
    channel_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '支付渠道名称',
    arrival_status      VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|ARRIVED|FAILED',
    audit_status        VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|SUCCESS|FAILED|REJECTED',
    risk_flag           TINYINT         NOT NULL DEFAULT 0 COMMENT '1=大额待审',
    submit_time         DATETIME        NOT NULL COMMENT '提交时间',
    audit_time          DATETIME        DEFAULT NULL COMMENT '审核时间',
    auditor_id          BIGINT          DEFAULT NULL COMMENT '审核人ID',
    auditor_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核人姓名',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_fra_audit_no (audit_no),
    UNIQUE KEY uk_fra_order (order_no),
    KEY idx_fra_status (audit_status, submit_time),
    KEY idx_fra_user (user_id, submit_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务充值审核';

-- 2. 提现审核
CREATE TABLE IF NOT EXISTS finance_withdraw_audit (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    audit_no            VARCHAR(32)     NOT NULL COMMENT '审核单号',
    order_no            VARCHAR(64)     NOT NULL COMMENT '提现订单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '申请提现金额',
    fee                 DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '手续费',
    actual_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '实际到账金额',
    withdraw_method     VARCHAR(32)     NOT NULL DEFAULT 'BANK' COMMENT 'BANK|USDT',
    account_info        VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '银行卡/USDT地址',
    audit_status        VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|RISK_REVIEW|APPROVED|REJECTED|PAID',
    risk_status         VARCHAR(16)     NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL|FLAGGED|BLOCKED',
    apply_time          DATETIME        NOT NULL COMMENT '申请时间',
    audit_time          DATETIME        DEFAULT NULL COMMENT '审核时间',
    auditor_id          BIGINT          DEFAULT NULL COMMENT '审核人ID',
    auditor_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审核人姓名',
    payer_id            BIGINT          DEFAULT NULL COMMENT '出款人ID',
    payer_name          VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '出款人姓名',
    paid_time           DATETIME        DEFAULT NULL COMMENT '出款时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_fwa_audit_no (audit_no),
    UNIQUE KEY uk_fwa_order (order_no),
    KEY idx_fwa_status (audit_status, apply_time),
    KEY idx_fwa_user (user_id, apply_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务提现审核';

-- 3. 人工加减款
CREATE TABLE IF NOT EXISTS finance_manual_adjust (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    adjust_no           VARCHAR(32)     NOT NULL COMMENT '调整单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    direction           VARCHAR(8)      NOT NULL COMMENT 'IN|OUT',
    amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '调整金额',
    before_balance      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '调整前余额',
    after_balance       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '调整后余额',
    currency            VARCHAR(16)     NOT NULL DEFAULT 'CNY' COMMENT '币种',
    reason              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '调整原因',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|APPROVED|REJECTED|EXECUTED',
    operator_id         BIGINT          NOT NULL COMMENT '操作人ID',
    operator_name       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '操作人姓名',
    approver_id         BIGINT          DEFAULT NULL COMMENT '审批人ID',
    approver_name       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '审批人姓名',
    approve_time        DATETIME        DEFAULT NULL COMMENT '审批时间',
    execute_time        DATETIME        DEFAULT NULL COMMENT '执行时间',
    related_ledger_no   VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联账变流水号',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_fma_no (adjust_no),
    KEY idx_fma_status (status, create_time),
    KEY idx_fma_user (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='人工加减款';

-- 4. 三方转账记录
CREATE TABLE IF NOT EXISTS finance_transfer_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    transfer_no         VARCHAR(32)     NOT NULL COMMENT '转账单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    platform            VARCHAR(32)     NOT NULL COMMENT 'AG|PP|PG|CQ9|JDB|BBIN|EVO',
    direction           VARCHAR(8)      NOT NULL COMMENT 'IN|OUT',
    amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '转账金额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS' COMMENT 'PENDING|SUCCESS|FAILED',
    related_order_no    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联订单号',
    transfer_time       DATETIME        NOT NULL COMMENT '转账时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_ftr_no (transfer_no),
    KEY idx_ftr_user_time (user_id, transfer_time),
    KEY idx_ftr_platform (platform, transfer_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='三方转账记录';

-- 5. 财务日报
CREATE TABLE IF NOT EXISTS finance_daily_report (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    report_date         DATE            NOT NULL COMMENT '报表日期',
    total_recharge      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '充值总额',
    total_withdraw      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '提现总额',
    recharge_user_count INT             NOT NULL DEFAULT 0 COMMENT '充值用户数',
    withdraw_user_count INT             NOT NULL DEFAULT 0 COMMENT '提现用户数',
    total_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注总额',
    total_win_loss      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '会员输赢总额',
    platform_ggr        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '平台GGR',
    platform_net_profit DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '平台净利润',
    sport_bet           DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '体育投注额',
    sport_ggr           DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '体育GGR',
    lottery_bet         DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '彩票投注额',
    lottery_ggr         DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '彩票GGR',
    live_bet            DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '真人投注额',
    live_ggr            DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '真人GGR',
    slot_bet            DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '电子投注额',
    slot_ggr            DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '电子GGR',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_fdr_date (report_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务日报';

-- 6. 财务月报
CREATE TABLE IF NOT EXISTS finance_monthly_report (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    report_month        CHAR(7)         NOT NULL COMMENT 'YYYY-MM',
    total_recharge      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '充值总额',
    total_withdraw      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '提现总额',
    total_turnover      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '总流水',
    platform_ggr        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '平台GGR',
    platform_net_profit DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '平台净利润',
    agent_commission    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '代理佣金支出',
    vip_reward          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT 'VIP礼金支出',
    activity_reward     DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '活动奖励支出',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_fmr_month (report_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务月报';

-- 7. 风险资金监控
CREATE TABLE IF NOT EXISTS finance_risk_monitor (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    risk_type           VARCHAR(32)     NOT NULL COMMENT 'LARGE_RECHARGE|LARGE_WITHDRAW|FREQUENT_WITHDRAW|ARBITRAGE|CYCLE_RW|HEDGE_BET|ABNORMAL_TURNOVER',
    risk_score          INT             NOT NULL DEFAULT 0 COMMENT '0-100',
    risk_reason         VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '风控原因',
    related_amount      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '关联金额',
    related_order_no    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联订单号',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|CONFIRMED|DISMISSED|FROZEN',
    handler_id          BIGINT          DEFAULT NULL COMMENT '处理人ID',
    handler_name        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '处理人姓名',
    handle_time         DATETIME        DEFAULT NULL COMMENT '处理时间',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_frm_user (user_id, status),
    KEY idx_frm_type (risk_type, status),
    KEY idx_frm_score (risk_score, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风险资金监控';

-- 大额阈值配置（可后台扩展，此处种子）
-- 充值>10000、提现>5000 触发风控
