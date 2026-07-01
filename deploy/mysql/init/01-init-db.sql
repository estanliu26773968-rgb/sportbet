-- SportBet MySQL initialization script
-- Charset: utf8mb4 | Engine: InnoDB

CREATE DATABASE IF NOT EXISTS sportbet DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sportbet;

-- ==================== 用户模块 ====================
CREATE TABLE IF NOT EXISTS users (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '用户主键ID',
    username        VARCHAR(64)     NOT NULL COMMENT '登录用户名',
    password_hash   VARCHAR(128)    NOT NULL COMMENT '密码哈希值',
    salt            VARCHAR(32)     DEFAULT NULL COMMENT '密码加密盐值',
    phone           VARCHAR(20)     DEFAULT NULL COMMENT '绑定手机号',
    email           VARCHAR(128)    DEFAULT NULL COMMENT '绑定电子邮箱',
    nickname        VARCHAR(64)     DEFAULT NULL COMMENT '用户昵称',
    avatar_url      VARCHAR(256)    DEFAULT NULL COMMENT '头像URL地址',
    invite_code     VARCHAR(16)     NOT NULL COMMENT '用户专属邀请码',
    inviter_id      BIGINT          DEFAULT NULL COMMENT '邀请人用户ID',
    agent_id        BIGINT          DEFAULT NULL COMMENT '所属代理ID',
    kyc_status      TINYINT         NOT NULL DEFAULT 0 COMMENT 'KYC实名认证状态（0未认证 1审核中 2已通过 3已拒绝）',
    kyc_real_name   VARCHAR(64)     DEFAULT NULL COMMENT 'KYC实名姓名',
    kyc_id_number   VARCHAR(64)     DEFAULT NULL COMMENT 'KYC证件号码',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '账号状态（0禁用 1正常）',
    last_login_at   DATETIME        DEFAULT NULL COMMENT '最后登录时间',
    last_login_ip   VARCHAR(45)     DEFAULT NULL COMMENT '最后登录IP地址',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记（0否 1是）',
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_phone (phone),
    UNIQUE KEY uk_email (email),
    UNIQUE KEY uk_invite_code (invite_code),
    KEY idx_inviter_id (inviter_id),
    KEY idx_agent_id (agent_id),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台用户主表';

CREATE TABLE IF NOT EXISTS user_profile (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id         BIGINT          NOT NULL COMMENT '关联用户ID',
    role            VARCHAR(32)     NOT NULL DEFAULT 'USER' COMMENT '用户角色（USER/AGENT/ADMIN等）',
    nickname        VARCHAR(64)     DEFAULT NULL COMMENT '展示昵称',
    avatar_url      VARCHAR(256)    DEFAULT NULL COMMENT '展示头像URL',
    gender          TINYINT         DEFAULT NULL COMMENT '性别（0未知 1男 2女）',
    birthday        DATE            DEFAULT NULL COMMENT '出生日期',
    bio             VARCHAR(256)    DEFAULT NULL COMMENT '个人简介',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户扩展资料表';

CREATE TABLE IF NOT EXISTS login_log (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id         BIGINT          DEFAULT NULL COMMENT '登录用户ID',
    username        VARCHAR(64)     DEFAULT NULL COMMENT '登录用户名',
    login_ip        VARCHAR(45)     NOT NULL COMMENT '登录IP地址',
    user_agent      VARCHAR(512)    DEFAULT NULL COMMENT '浏览器/客户端标识',
    device_type     VARCHAR(32)     DEFAULT NULL COMMENT '设备类型（PC/H5/APP等）',
    login_status    TINYINT         NOT NULL COMMENT '登录结果（0失败 1成功）',
    fail_reason     VARCHAR(64)     DEFAULT NULL COMMENT '登录失败原因',
    login_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    KEY idx_user_id_login_at (user_id, login_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录审计日志表';

-- ==================== 钱包模块 ====================
CREATE TABLE IF NOT EXISTS wallet_account (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '所属用户ID',
    account_type        VARCHAR(16)     NOT NULL COMMENT '账户类型（MAIN主账户等）',
    currency            VARCHAR(16)     NOT NULL COMMENT '币种（CNY/USDT等）',
    chain_type          VARCHAR(16)     DEFAULT NULL COMMENT '区块链网络类型（加密货币账户用）',
    available_balance   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '可用余额',
    frozen_balance      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '冻结余额',
    version             INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '账户状态（0禁用 1正常）',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_type_currency_chain (user_id, account_type, currency, chain_type),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户钱包账户表';

CREATE TABLE IF NOT EXISTS wallet_ledger (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    ledger_no           VARCHAR(32)     NOT NULL COMMENT '资金流水单号',
    account_id          BIGINT          NOT NULL COMMENT '钱包账户ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    biz_type            VARCHAR(32)     NOT NULL COMMENT '业务类型（RECHARGE/WITHDRAW/BET/WIN等）',
    biz_order_no        VARCHAR(64)     NOT NULL COMMENT '关联业务单号',
    direction           VARCHAR(8)      NOT NULL COMMENT '资金方向（IN入账 OUT出账）',
    amount              DECIMAL(18,4)   NOT NULL COMMENT '变动金额',
    before_available    DECIMAL(18,4)   NOT NULL COMMENT '变动前可用余额',
    after_available     DECIMAL(18,4)   NOT NULL COMMENT '变动后可用余额',
    before_frozen       DECIMAL(18,4)   NOT NULL COMMENT '变动前冻结余额',
    after_frozen        DECIMAL(18,4)   NOT NULL COMMENT '变动后冻结余额',
    remark              VARCHAR(256)    DEFAULT NULL COMMENT '流水备注说明',
    operator_id         BIGINT          DEFAULT NULL COMMENT '操作人ID（系统操作为空）',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入账时间',
    UNIQUE KEY uk_ledger_no (ledger_no),
    UNIQUE KEY uk_biz_idempotent (biz_type, biz_order_no, direction),
    KEY idx_account_id_created (account_id, created_at),
    KEY idx_user_id_biz_type (user_id, biz_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包资金流水账簿表';

CREATE TABLE IF NOT EXISTS wallet_freeze (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    freeze_no           VARCHAR(32)     NOT NULL COMMENT '冻结单号',
    account_id          BIGINT          NOT NULL COMMENT '钱包账户ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    biz_type            VARCHAR(32)     NOT NULL COMMENT '业务类型（WITHDRAW/BET等）',
    biz_order_no        VARCHAR(64)     NOT NULL COMMENT '关联业务单号',
    amount              DECIMAL(18,4)   NOT NULL COMMENT '冻结金额',
    status              TINYINT         NOT NULL COMMENT '冻结状态（0冻结中 1已解冻 2已扣划）',
    ledger_id           BIGINT          DEFAULT NULL COMMENT '冻结入账流水ID',
    unfreeze_ledger_id  BIGINT          DEFAULT NULL COMMENT '解冻出账流水ID',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_freeze_no (freeze_no),
    UNIQUE KEY uk_biz_order (biz_type, biz_order_no),
    KEY idx_account_status (account_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包资金冻结记录表';

-- ==================== 支付模块 ====================
CREATE TABLE IF NOT EXISTS payment_channel (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    channel_code    VARCHAR(32)     NOT NULL COMMENT '支付渠道编码',
    channel_name    VARCHAR(64)     NOT NULL COMMENT '支付渠道名称',
    channel_type    VARCHAR(16)     NOT NULL COMMENT '渠道类型（BANK/ALIPAY/WECHAT等）',
    direction       VARCHAR(8)      NOT NULL COMMENT '资金方向（IN充值 OUT提现）',
    merchant_id     VARCHAR(64)     DEFAULT NULL COMMENT '第三方商户号',
    api_key         VARCHAR(256)    DEFAULT NULL COMMENT '渠道API密钥',
    callback_url    VARCHAR(256)    DEFAULT NULL COMMENT '异步回调通知地址',
    settlement_type VARCHAR(8)      NOT NULL COMMENT '结算周期（T0/T1等）',
    fee_rate        DECIMAL(8,4)    DEFAULT 0.0000 COMMENT '手续费费率',
    min_amount      DECIMAL(18,4)   DEFAULT NULL COMMENT '单笔最小金额',
    max_amount      DECIMAL(18,4)   DEFAULT NULL COMMENT '单笔最大金额',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '渠道状态（0禁用 1启用）',
    config_json     JSON            DEFAULT NULL COMMENT '渠道扩展配置JSON',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_channel_code (channel_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付渠道配置表';

CREATE TABLE IF NOT EXISTS recharge_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '充值订单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    channel_id          BIGINT          DEFAULT NULL COMMENT '支付渠道ID',
    amount              DECIMAL(18,4)   NOT NULL COMMENT '申请充值金额',
    actual_amount       DECIMAL(18,4)   DEFAULT NULL COMMENT '实际到账金额',
    fee                 DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '渠道手续费',
    currency            VARCHAR(16)     NOT NULL DEFAULT 'CNY' COMMENT '充值币种',
    channel             VARCHAR(32)     DEFAULT NULL COMMENT '支付渠道编码（BANK/ALIPAY/WECHAT）',
    status              TINYINT         NOT NULL COMMENT '订单状态（0待支付 1已支付 2已取消 3已过期）',
    channel_order_no    VARCHAR(64)     DEFAULT NULL COMMENT '第三方渠道订单号',
    pay_url             VARCHAR(512)    DEFAULT NULL COMMENT '支付跳转链接',
    expire_at           DATETIME        DEFAULT NULL COMMENT '订单过期时间',
    paid_at             DATETIME        DEFAULT NULL COMMENT '支付完成时间',
    success_at          DATETIME        DEFAULT NULL COMMENT '业务成功时间',
    ledger_id           BIGINT          DEFAULT NULL COMMENT '关联入账流水ID',
    client_ip           VARCHAR(45)     DEFAULT NULL COMMENT '下单客户端IP',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id_status (user_id, status),
    KEY idx_channel_order_no (channel_order_no),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户充值订单表';

CREATE TABLE IF NOT EXISTS withdraw_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '提现订单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    channel_id          BIGINT          DEFAULT NULL COMMENT '支付渠道ID',
    amount              DECIMAL(18,4)   NOT NULL COMMENT '申请提现金额',
    fee                 DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '提现手续费',
    actual_amount       DECIMAL(18,4)   DEFAULT NULL COMMENT '实际打款金额',
    currency            VARCHAR(16)     NOT NULL COMMENT '提现币种',
    bank_info           JSON            DEFAULT NULL COMMENT '收款账户信息JSON',
    status              TINYINT         NOT NULL COMMENT '订单状态（0待审核 1审核通过 2已打款 3已拒绝 4已取消）',
    audit_user_id       BIGINT          DEFAULT NULL COMMENT '审核人ID',
    audit_remark        VARCHAR(256)    DEFAULT NULL COMMENT '审核备注',
    audit_at            DATETIME        DEFAULT NULL COMMENT '审核时间',
    channel_order_no    VARCHAR(64)     DEFAULT NULL COMMENT '第三方渠道订单号',
    freeze_ledger_id    BIGINT          DEFAULT NULL COMMENT '冻结流水ID',
    debit_ledger_id     BIGINT          DEFAULT NULL COMMENT '扣款流水ID',
    paid_at             DATETIME        DEFAULT NULL COMMENT '打款完成时间',
    success_at          DATETIME        DEFAULT NULL COMMENT '业务成功时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id_status (user_id, status),
    KEY idx_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户提现订单表';

CREATE TABLE IF NOT EXISTS payment_callback (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    callback_id     VARCHAR(64)     NOT NULL COMMENT '回调唯一标识',
    order_no        VARCHAR(32)     NOT NULL COMMENT '关联平台订单号',
    channel_code    VARCHAR(32)     NOT NULL COMMENT '支付渠道编码',
    callback_type   VARCHAR(16)     NOT NULL COMMENT '回调类型（RECHARGE/WITHDRAW等）',
    raw_body        TEXT            NOT NULL COMMENT '原始回调报文',
    parsed_amount   DECIMAL(18,4)   DEFAULT NULL COMMENT '解析后的交易金额',
    sign_valid      TINYINT         NOT NULL COMMENT '签名校验结果（0无效 1有效）',
    process_status  TINYINT         NOT NULL COMMENT '处理状态（0待处理 1已成功 2已失败）',
    error_msg       VARCHAR(512)    DEFAULT NULL COMMENT '处理失败错误信息',
    client_ip       VARCHAR(45)     DEFAULT NULL COMMENT '回调来源IP',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '接收时间',
    processed_at    DATETIME        DEFAULT NULL COMMENT '处理完成时间',
    UNIQUE KEY uk_callback_id (callback_id),
    KEY idx_order_no (order_no),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付渠道异步回调记录表';

CREATE TABLE IF NOT EXISTS reconciliation_record (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    recon_no                VARCHAR(32)     NOT NULL COMMENT '对账单号',
    channel_id              BIGINT          NOT NULL COMMENT '支付渠道ID',
    recon_date              DATE            NOT NULL COMMENT '对账日期',
    channel_total_amount    DECIMAL(18,4)   DEFAULT NULL COMMENT '渠道侧交易总额',
    platform_total_amount   DECIMAL(18,4)   DEFAULT NULL COMMENT '平台侧交易总额',
    diff_amount             DECIMAL(18,4)   DEFAULT NULL COMMENT '金额差异',
    channel_total_count     INT             DEFAULT NULL COMMENT '渠道侧交易笔数',
    platform_total_count    INT             DEFAULT NULL COMMENT '平台侧交易笔数',
    diff_count              INT             DEFAULT NULL COMMENT '笔数差异',
    status                  TINYINT         NOT NULL COMMENT '对账状态（0待对账 1一致 2存在差异）',
    diff_detail             JSON            DEFAULT NULL COMMENT '差异明细JSON',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_recon_no (recon_no),
    UNIQUE KEY uk_channel_date (channel_id, recon_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付渠道日对账记录表';

INSERT INTO payment_channel (id, channel_code, channel_name, channel_type, direction, merchant_id, api_key,
                             settlement_type, fee_rate, min_amount, max_amount, status, config_json)
VALUES
    (10001, 'BANK', '银行卡充值', 'BANK', 'IN', 'MCH_BANK', 'sportbet-bank-secret-key', 'T1', 0.0000, 100.0000, 50000.0000, 1, '{"dailyLimit":"200000.0000"}'),
    (10002, 'ALIPAY', '支付宝', 'ALIPAY', 'IN', 'MCH_ALIPAY', 'sportbet-alipay-secret-key', 'T0', 0.0060, 10.0000, 50000.0000, 1, '{"dailyLimit":"100000.0000"}'),
    (10003, 'WECHAT', '微信支付', 'WECHAT', 'IN', 'MCH_WECHAT', 'sportbet-wechat-secret-key', 'T0', 0.0060, 10.0000, 50000.0000, 1, '{"dailyLimit":"100000.0000"}'),
    (10004, 'LOCAL', '本地支付', 'LOCAL', 'IN', 'MCH_LOCAL', 'sportbet-local-secret-key', 'T0', 0.0100, 10.0000, 20000.0000, 1, '{"dailyLimit":"50000.0000"}')
ON DUPLICATE KEY UPDATE channel_name = VALUES(channel_name);
