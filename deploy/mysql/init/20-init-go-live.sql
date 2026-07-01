-- ==================== Phase 8 生产上线收口 ====================
USE sportbet;

-- 1. 事务性 Outbox（本地消息表）
CREATE TABLE IF NOT EXISTS event_outbox (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    aggregate_type      VARCHAR(32)     NOT NULL COMMENT '聚合根类型：BET_ORDER注单|WITHDRAW提现|RECHARGE充值',
    aggregate_id        VARCHAR(64)     NOT NULL COMMENT '聚合根ID，如订单号',
    event_type          VARCHAR(64)     NOT NULL COMMENT '事件类型：WALLET_FREEZE钱包冻结|WALLET_SETTLE钱包结算|BET_CONFIRMED注单确认',
    payload_json        JSON            NOT NULL COMMENT '事件载荷JSON',
    trace_id            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '链路追踪ID',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '发布状态：PENDING待发布|PUBLISHED已发布|FAILED发布失败',
    retry_count         INT             NOT NULL DEFAULT 0 COMMENT '重试次数',
    published_at        DATETIME        DEFAULT NULL COMMENT '发布时间',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_eo_status (status, create_time),
    KEY idx_eo_aggregate (aggregate_type, aggregate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事务性Outbox本地消息表';

-- 2. 资金审计链路
CREATE TABLE IF NOT EXISTS fund_audit_trace (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    trace_id            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '链路追踪ID',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    order_no            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '业务订单号',
    biz_type            VARCHAR(32)     NOT NULL COMMENT '业务类型：SPORT_BET体育下注|WITHDRAW提现|RECHARGE充值|SETTLE结算',
    phase               VARCHAR(32)     NOT NULL COMMENT '资金阶段：BET_PLACED下注|WALLET_FREEZE钱包冻结|LEDGER流水|ACCOUNT_CHANGE账变|SETTLED已结算',
    ref_table           VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联数据表名',
    ref_id              BIGINT          DEFAULT NULL COMMENT '关联记录ID',
    ref_no              VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联单号',
    amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '变动金额',
    before_balance      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '变动前余额',
    after_balance       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '变动后余额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS' COMMENT '处理状态',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_fat_trace (trace_id),
    KEY idx_fat_user_order (user_id, order_no),
    KEY idx_fat_order (order_no, phase)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资金审计链路表';

-- 3. 风控决策日志
CREATE TABLE IF NOT EXISTS risk_decision_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    record_no           VARCHAR(64)     NOT NULL COMMENT '决策记录单号',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    biz_type            VARCHAR(32)     NOT NULL COMMENT '业务类型',
    biz_order_no        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联业务单号',
    risk_score          INT             NOT NULL DEFAULT 0 COMMENT '综合风险评分，范围0-100',
    decision            VARCHAR(16)     NOT NULL COMMENT '风控决策：ALLOW放行|REVIEW人工审核|FREEZE冻结|BLOCK拦截',
    hit_rules_json      JSON            DEFAULT NULL COMMENT '命中规则明细JSON',
    client_ip           VARCHAR(45)     NOT NULL DEFAULT '' COMMENT '客户端IP地址',
    trace_id            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '链路追踪ID',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_rdl_no (record_no),
    KEY idx_rdl_user (user_id, create_time),
    KEY idx_rdl_decision (decision, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控决策日志表';
