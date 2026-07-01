-- ==================== Phase 9 平台商业化升级 ====================
USE sportbet;

-- 1. 多租户主表
CREATE TABLE IF NOT EXISTS sys_tenant (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_code         VARCHAR(32)     NOT NULL COMMENT '租户编码',
    tenant_name         VARCHAR(128)    NOT NULL COMMENT '租户名称',
    brand_code          VARCHAR(32)     NOT NULL DEFAULT 'default' COMMENT '默认品牌编码',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=停用',
    timezone            VARCHAR(32)     NOT NULL DEFAULT 'Asia/Shanghai' COMMENT '时区',
    default_locale      VARCHAR(16)     NOT NULL DEFAULT 'zh_CN' COMMENT '默认语言区域',
    default_currency    VARCHAR(8)      NOT NULL DEFAULT 'CNY' COMMENT '默认结算币种',
    contact_email       VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '联系邮箱',
    expire_time         DATETIME        DEFAULT NULL COMMENT '租户到期时间',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_tenant_code (tenant_code),
    KEY idx_tenant_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SaaS多租户主表';

CREATE TABLE IF NOT EXISTS tenant_brand (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL COMMENT '租户ID',
    brand_code          VARCHAR(32)     NOT NULL COMMENT '品牌编码',
    brand_name          VARCHAR(128)    NOT NULL COMMENT '品牌名称',
    logo_url            VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '品牌Logo地址',
    theme_json          JSON            DEFAULT NULL COMMENT '白标主题配置JSON',
    domain              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '品牌域名',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=停用',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_tenant_brand (tenant_id, brand_code),
    KEY idx_brand_domain (domain)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='白标品牌配置表';

CREATE TABLE IF NOT EXISTS tenant_config (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL COMMENT '租户ID',
    config_group        VARCHAR(32)     NOT NULL COMMENT '配置分组：RISK风控|ACTIVITY活动|VIP贵宾|FINANCE财务|GATEWAY网关',
    config_key          VARCHAR(64)     NOT NULL COMMENT '配置键名',
    config_value        TEXT            NOT NULL COMMENT '配置值',
    env                 VARCHAR(16)     NOT NULL DEFAULT 'prod' COMMENT '运行环境：dev|test|prod',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_tc_tenant_key (tenant_id, config_group, config_key, env),
    KEY idx_tc_tenant (tenant_id, config_group)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户独立配置表';

-- 2. 核心表 tenant_id 隔离（默认租户=1，兼容存量数据）
ALTER TABLE users ADD COLUMN tenant_id BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID' AFTER id;
ALTER TABLE users ADD KEY idx_users_tenant (tenant_id);

ALTER TABLE wallet_account ADD COLUMN tenant_id BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID' AFTER id;
ALTER TABLE wallet_account ADD KEY idx_wa_tenant (tenant_id);

ALTER TABLE bet_order ADD COLUMN tenant_id BIGINT NOT NULL DEFAULT 1 COMMENT '租户ID' AFTER id;
ALTER TABLE bet_order ADD KEY idx_bo_tenant (tenant_id);

-- 3. Feature Toggle 开关中心
CREATE TABLE IF NOT EXISTS feature_toggle (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    feature_key         VARCHAR(64)     NOT NULL COMMENT '功能开关键名，如enable_new_odds_engine',
    feature_name        VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '功能名称',
    enabled             TINYINT         NOT NULL DEFAULT 1 COMMENT '是否启用：1=是 0=否',
    scope_type          VARCHAR(16)     NOT NULL DEFAULT 'GLOBAL' COMMENT '生效范围：GLOBAL全局|USER会员|VIP贵宾|AGENT代理|REGION地区|PERCENT百分比',
    scope_value         JSON            DEFAULT NULL COMMENT '范围参数JSON',
    default_value       TINYINT         NOT NULL DEFAULT 0 COMMENT '未命中规则时的默认值：1=开启 0=关闭',
    priority            INT             NOT NULL DEFAULT 0 COMMENT '优先级，数值越大越优先',
    remark              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_ft_tenant_key (tenant_id, feature_key),
    KEY idx_ft_enabled (tenant_id, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='功能开关中心表';

-- 4. Campaign 活动引擎
CREATE TABLE IF NOT EXISTS campaign_definition (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    campaign_code       VARCHAR(64)     NOT NULL COMMENT '活动编码',
    campaign_name       VARCHAR(128)    NOT NULL COMMENT '活动名称',
    campaign_type       VARCHAR(32)     NOT NULL COMMENT '活动类型：RECHARGE充值|REBATE返水|VIP贵宾|REFERRAL推荐|CUSTOM自定义',
    condition_json      JSON            NOT NULL COMMENT '触发条件JSON（IF）',
    action_json         JSON            NOT NULL COMMENT '奖励动作JSON（THEN）',
    start_time          DATETIME        NOT NULL COMMENT '活动开始时间',
    end_time            DATETIME        NOT NULL COMMENT '活动结束时间',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    priority            INT             NOT NULL DEFAULT 0 COMMENT '优先级，数值越大越优先',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_cd_tenant_code (tenant_id, campaign_code),
    KEY idx_cd_active (tenant_id, status, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='营销活动引擎定义表';

CREATE TABLE IF NOT EXISTS campaign_execution_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    campaign_id         BIGINT          NOT NULL COMMENT '活动定义ID',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    biz_type            VARCHAR(32)     NOT NULL COMMENT '业务类型',
    biz_order_no        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联业务单号',
    trigger_event       VARCHAR(64)     NOT NULL COMMENT '触发事件名称',
    reward_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '奖励金额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS' COMMENT '执行状态',
    detail_json         JSON            DEFAULT NULL COMMENT '执行明细JSON',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_cel_user (tenant_id, user_id, create_time),
    KEY idx_cel_campaign (campaign_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='营销活动执行日志表';

-- 5. 统一结算引擎
CREATE TABLE IF NOT EXISTS settlement_batch (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    batch_no            VARCHAR(64)     NOT NULL COMMENT '结算批次号',
    settle_type         VARCHAR(32)     NOT NULL COMMENT '结算类型：VIP贵宾|AGENT代理|CAMPAIGN活动|THIRDPARTY_REBATE第三方返水',
    settle_date         DATE            NOT NULL COMMENT '结算日期',
    total_count         INT             NOT NULL DEFAULT 0 COMMENT '结算总笔数',
    total_amount        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '结算总金额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '批次状态：PENDING待处理|RUNNING执行中|DONE已完成|FAILED失败',
    remark              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    finish_time         DATETIME        DEFAULT NULL COMMENT '完成时间',
    UNIQUE KEY uk_sb_batch (batch_no),
    KEY idx_sb_tenant_date (tenant_id, settle_type, settle_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一结算批次表';

CREATE TABLE IF NOT EXISTS settlement_item (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    batch_id            BIGINT          NOT NULL COMMENT '结算批次ID',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    settle_type         VARCHAR(32)     NOT NULL COMMENT '结算类型',
    ref_order_no        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联订单号',
    amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '结算金额',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '明细状态',
    ledger_id           BIGINT          DEFAULT NULL COMMENT '关联钱包流水ID',
    error_msg           VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '失败原因',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_si_batch (batch_id),
    KEY idx_si_user (tenant_id, user_id, settle_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一结算明细表';

-- 6. 国际化
CREATE TABLE IF NOT EXISTS i18n_message (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    message_key         VARCHAR(128)    NOT NULL COMMENT '消息键名',
    locale              VARCHAR(16)     NOT NULL COMMENT '语言区域：zh_CN|en_US|th_TH|vi_VN',
    message_value       TEXT            NOT NULL COMMENT '消息文本内容',
    module              VARCHAR(32)     NOT NULL DEFAULT 'COMMON' COMMENT '所属模块',
    tenant_id           BIGINT          NOT NULL DEFAULT 0 COMMENT '租户ID，0表示全局',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_i18n_key (message_key, locale, tenant_id),
    KEY idx_i18n_module (module, locale)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='多语言消息表';

CREATE TABLE IF NOT EXISTS tenant_currency (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL COMMENT '租户ID',
    currency_code       VARCHAR(8)      NOT NULL COMMENT '币种代码：CNY|USD|USDT|THB|VND',
    currency_name       VARCHAR(64)     NOT NULL COMMENT '币种名称',
    symbol              VARCHAR(8)      NOT NULL DEFAULT '' COMMENT '币种符号',
    exchange_rate       DECIMAL(18,8)   NOT NULL DEFAULT 1.00000000 COMMENT '兑基准币汇率',
    is_default          TINYINT         NOT NULL DEFAULT 0 COMMENT '是否默认币种：1=是 0=否',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_tc_currency (tenant_id, currency_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户多币种配置表';

-- 7. API Gateway 企业级
CREATE TABLE IF NOT EXISTS gateway_ip_whitelist (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    ip_cidr             VARCHAR(64)     NOT NULL COMMENT 'IP或CIDR网段',
    path_pattern        VARCHAR(128)    NOT NULL DEFAULT '/api/open/**' COMMENT 'API路径匹配规则',
    remark              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '备注说明',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=生效 0=失效',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_giw_tenant (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API网关IP白名单表';

CREATE TABLE IF NOT EXISTS gateway_api_key (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL COMMENT '租户ID',
    api_key             VARCHAR(64)     NOT NULL COMMENT 'API密钥',
    api_secret_hash     VARCHAR(128)    NOT NULL COMMENT 'API密钥哈希值',
    partner_name        VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '合作方名称',
    rate_limit_qps      INT             NOT NULL DEFAULT 100 COMMENT '限流QPS上限',
    allowed_paths       JSON            DEFAULT NULL COMMENT '允许访问的API路径JSON',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    expire_time         DATETIME        DEFAULT NULL COMMENT '密钥过期时间',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_gak_key (api_key),
    KEY idx_gak_tenant (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开放平台API密钥表';

CREATE TABLE IF NOT EXISTS gateway_rate_limit_rule (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    path_pattern        VARCHAR(128)    NOT NULL COMMENT 'API路径匹配规则',
    rate_limit_qps      INT             NOT NULL DEFAULT 200 COMMENT '限流QPS上限',
    burst               INT             NOT NULL DEFAULT 50 COMMENT '突发流量容量',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_grl_path (tenant_id, path_pattern)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API网关动态限流规则表';

-- 8. 可观测性
CREATE TABLE IF NOT EXISTS observability_alert_rule (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    rule_code           VARCHAR(64)     NOT NULL COMMENT '告警规则编码',
    metric_name         VARCHAR(64)     NOT NULL COMMENT '监控指标：error_rate错误率|mq_backlog消息积压|p99_latency毫秒延迟',
    threshold           DECIMAL(10,4)   NOT NULL COMMENT '告警阈值',
    window_seconds      INT             NOT NULL DEFAULT 60 COMMENT '统计窗口（秒）',
    action              VARCHAR(32)     NOT NULL DEFAULT 'ALERT' COMMENT '触发动作：ALERT告警|CIRCUIT_BREAK熔断',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_oar_code (rule_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='可观测性异常告警规则表';

-- 9. 种子数据
INSERT IGNORE INTO sys_tenant (id, tenant_code, tenant_name, brand_code, default_locale, default_currency)
VALUES (1, 'default', '默认租户', 'sportbet', 'zh_CN', 'CNY');

INSERT IGNORE INTO tenant_brand (id, tenant_id, brand_code, brand_name, domain)
VALUES (1, 1, 'sportbet', 'SportBet', 'localhost');

INSERT IGNORE INTO feature_toggle (id, tenant_id, feature_key, feature_name, enabled, scope_type, default_value)
VALUES
(1, 1, 'enable_new_odds_engine', '新赔率引擎', 0, 'GLOBAL', 0),
(2, 1, 'activity.global.enabled', '全局活动开关', 1, 'GLOBAL', 1),
(3, 1, 'vip.growth.enabled', 'VIP成长体系', 1, 'GLOBAL', 1);

INSERT IGNORE INTO tenant_currency (id, tenant_id, currency_code, currency_name, symbol, is_default)
VALUES
(1, 1, 'CNY', '人民币', '¥', 1),
(2, 1, 'USDT', '泰达币', '₮', 0),
(3, 1, 'USD', '美元', '$', 0);

INSERT IGNORE INTO i18n_message (id, message_key, locale, message_value, module)
VALUES
(1, 'error.balance_not_enough', 'zh_CN', '余额不足', 'COMMON'),
(2, 'error.balance_not_enough', 'en_US', 'Insufficient balance', 'COMMON'),
(3, 'error.balance_not_enough', 'th_TH', 'ยอดเงินไม่เพียงพอ', 'COMMON'),
(4, 'error.balance_not_enough', 'vi_VN', 'Số dư không đủ', 'COMMON'),
(5, 'bet.success', 'zh_CN', '下注成功', 'SPORTSBOOK'),
(6, 'bet.success', 'en_US', 'Bet placed successfully', 'SPORTSBOOK');

INSERT IGNORE INTO gateway_rate_limit_rule (id, tenant_id, path_pattern, rate_limit_qps, burst)
VALUES
(1, 1, '/api/sportsbook/bet', 500, 100),
(2, 1, '/api/auth/login', 300, 50),
(3, 1, '/api/payment/withdraw', 50, 10);

INSERT IGNORE INTO observability_alert_rule (id, rule_code, metric_name, threshold, window_seconds, action)
VALUES
(1, 'HIGH_ERROR_RATE', 'error_rate', 0.05, 60, 'ALERT'),
(2, 'MQ_BACKLOG', 'mq_backlog', 1000, 120, 'ALERT'),
(3, 'P99_LATENCY', 'p99_latency_ms', 500, 60, 'CIRCUIT_BREAK');
