-- ==================== 生产级系统工程化 ====================
USE sportbet;

-- 1. 统一配置中心
CREATE TABLE IF NOT EXISTS config_center (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    config_key          VARCHAR(128)    NOT NULL COMMENT '配置键名',
    config_value        TEXT            NOT NULL COMMENT '配置值',
    config_group        VARCHAR(64)     NOT NULL DEFAULT 'default' COMMENT '配置分组：activity活动|risk风控|finance财务|vip贵宾|agent代理',
    env                 VARCHAR(16)     NOT NULL DEFAULT 'prod' COMMENT '运行环境：dev开发|test测试|prod生产',
    value_type          VARCHAR(16)     NOT NULL DEFAULT 'STRING' COMMENT '值类型：STRING字符串|NUMBER数值|JSON对象|BOOLEAN布尔',
    gray_enabled        TINYINT         NOT NULL DEFAULT 0 COMMENT '是否启用灰度：1=是 0=否',
    gray_value          TEXT            DEFAULT NULL COMMENT '灰度配置值',
    version             INT             NOT NULL DEFAULT 1 COMMENT '配置版本号',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    remark              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_cc_key_env (config_key, env),
    KEY idx_cc_group (config_group, env)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一配置中心表';

-- 2. 灰度发布规则
CREATE TABLE IF NOT EXISTS gray_release_rule (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    rule_code           VARCHAR(64)     NOT NULL COMMENT '规则编码',
    rule_name           VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '规则名称',
    feature_key         VARCHAR(128)    NOT NULL COMMENT '功能特性键名',
    strategy_type       VARCHAR(32)     NOT NULL COMMENT '灰度策略：USER_ID会员ID|VIP_LEVEL贵宾等级|AGENT_LINE代理线|PERCENT百分比',
    strategy_value      JSON            NOT NULL COMMENT '策略参数JSON',
    enabled             TINYINT         NOT NULL DEFAULT 1 COMMENT '是否启用：1=是 0=否',
    priority            INT             NOT NULL DEFAULT 0 COMMENT '优先级，数值越大越优先',
    rollback_on_error   TINYINT         NOT NULL DEFAULT 1 COMMENT '异常时自动回滚：1=是 0=否',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_grr_code (rule_code),
    KEY idx_grr_feature (feature_key, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='灰度发布规则表';

-- 3. 风控评分引擎 - 规则
CREATE TABLE IF NOT EXISTS risk_rule (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    rule_code           VARCHAR(64)     NOT NULL COMMENT '规则编码',
    rule_name           VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '规则名称',
    dimension           VARCHAR(32)     NOT NULL COMMENT '风控维度：IP地址|DEVICE设备|ARBITRAGE套利|BET_FREQ下注频率|WITHDRAW提现|FUND_CYCLE资金循环',
    score_weight        INT             NOT NULL DEFAULT 10 COMMENT '评分权重分，范围0-100',
    condition_json      JSON            NOT NULL COMMENT '规则触发条件JSON',
    action              VARCHAR(16)     NOT NULL DEFAULT 'SCORE' COMMENT '处置动作：SCORE计分|REVIEW人工审核|BLOCK拦截|FREEZE冻结',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序序号',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_rr_code (rule_code),
    KEY idx_rr_dim (dimension, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控评分规则表';

-- 4. 风控评分记录
CREATE TABLE IF NOT EXISTS risk_score_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    record_no           VARCHAR(64)     NOT NULL COMMENT '评分记录单号',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '会员账号',
    biz_type            VARCHAR(32)     NOT NULL COMMENT '业务类型：BET下注|WITHDRAW提现|RECHARGE充值|LOGIN登录|TRANSFER转账',
    biz_order_no        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联业务单号',
    risk_score          INT             NOT NULL DEFAULT 0 COMMENT '综合风险评分，范围0-100',
    decision            VARCHAR(16)     NOT NULL DEFAULT 'ALLOW' COMMENT '风控决策：ALLOW放行|LIMIT限额|REVIEW审核|FREEZE冻结',
    hit_rules_json      JSON            DEFAULT NULL COMMENT '命中规则明细JSON',
    client_ip           VARCHAR(45)     NOT NULL DEFAULT '' COMMENT '客户端IP地址',
    device_id           VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '设备指纹ID',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_rsr_no (record_no),
    KEY idx_rsr_user (user_id, create_time),
    KEY idx_rsr_score (risk_score, decision),
    KEY idx_rsr_biz (biz_type, biz_order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控评分记录表';

-- 5. 风控黑名单
CREATE TABLE IF NOT EXISTS risk_blacklist (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    blacklist_type      VARCHAR(32)     NOT NULL COMMENT '黑名单类型：IP地址|DEVICE设备|USER会员|BANK_CARD银行卡',
    blacklist_value     VARCHAR(256)    NOT NULL COMMENT '黑名单值',
    reason              VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '列入原因',
    expire_time         DATETIME        DEFAULT NULL COMMENT '过期时间，NULL为永久',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=生效 0=失效',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_rb_type_value (blacklist_type, blacklist_value),
    KEY idx_rb_expire (expire_time, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控黑名单表';

-- 6. API访问日志
CREATE TABLE IF NOT EXISTS api_access_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    trace_id            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '链路追踪ID',
    user_id             BIGINT          DEFAULT NULL COMMENT '会员ID',
    method              VARCHAR(16)     NOT NULL DEFAULT '' COMMENT 'HTTP请求方法',
    uri                 VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '请求URI路径',
    status_code         INT             NOT NULL DEFAULT 0 COMMENT 'HTTP响应状态码',
    duration_ms         INT             NOT NULL DEFAULT 0 COMMENT '请求耗时（毫秒）',
    client_ip           VARCHAR(45)     NOT NULL DEFAULT '' COMMENT '客户端IP地址',
    user_agent          VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '客户端User-Agent',
    api_version         VARCHAR(16)     NOT NULL DEFAULT 'v1' COMMENT 'API版本号',
    error_msg           VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '错误信息',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_aal_trace (trace_id),
    KEY idx_aal_user (user_id, create_time),
    KEY idx_aal_uri (uri(128), create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API访问日志表';

-- 7. MQ消费幂等记录
CREATE TABLE IF NOT EXISTS mq_consume_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    message_id          VARCHAR(128)    NOT NULL COMMENT '消息唯一ID',
    queue_name          VARCHAR(128)    NOT NULL COMMENT '消息队列名称',
    consumer_group      VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '消费者组名称',
    status              VARCHAR(16)     NOT NULL DEFAULT 'SUCCESS' COMMENT '消费状态：SUCCESS成功|FAILED失败|RETRY重试中',
    retry_count         INT             NOT NULL DEFAULT 0 COMMENT '重试次数',
    error_msg           VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '错误信息',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_mcl_msg (message_id, queue_name),
    KEY idx_mcl_status (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MQ幂等消费记录表';

-- 8. 网关IP黑名单
CREATE TABLE IF NOT EXISTS gateway_ip_blacklist (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    ip_address          VARCHAR(45)     NOT NULL COMMENT 'IP地址',
    reason              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '封禁原因',
    expire_time         DATETIME        DEFAULT NULL COMMENT '过期时间，NULL为永久封禁',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=生效 0=失效',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_gib_ip (ip_address)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='网关IP黑名单表';

-- ==================== 索引优化（首次执行，重复执行请忽略 Duplicate key name 错误） ====================
-- ALTER TABLE bet_order ADD INDEX idx_bo_user_time (user_id, create_time);
-- ALTER TABLE bet_order ADD INDEX idx_bo_status_time (status, create_time);
-- ALTER TABLE wallet_ledger ADD INDEX idx_wl_user_time (user_id, create_time);
-- ALTER TABLE wallet_ledger ADD INDEX idx_wl_biz (biz_type, biz_order_no);
-- ALTER TABLE account_change_log ADD INDEX idx_acl_user_time (user_id, create_time);
-- ALTER TABLE withdraw_order ADD INDEX idx_wo_user_status (user_id, status);
-- ALTER TABLE recharge_order ADD INDEX idx_ro_user_status (user_id, status);

-- ==================== 预置配置 ====================
INSERT INTO config_center (id, config_key, config_value, config_group, env, value_type, remark) VALUES
(190001, 'withdraw.daily.limit', '500000', 'finance', 'prod', 'NUMBER', '单日提现限额'),
(190002, 'withdraw.single.max', '50000', 'finance', 'prod', 'NUMBER', '单笔提现上限'),
(190003, 'risk.withdraw.score.threshold', '60', 'risk', 'prod', 'NUMBER', '提现风控审核阈值'),
(190004, 'risk.freeze.score.threshold', '80', 'risk', 'prod', 'NUMBER', '自动冻结阈值'),
(190005, 'vip.growth.enabled', 'true', 'vip', 'prod', 'BOOLEAN', 'VIP成长值开关'),
(190006, 'agent.commission.rate.default', '0.05', 'agent', 'prod', 'NUMBER', '默认佣金比例'),
(190007, 'activity.global.enabled', 'true', 'activity', 'prod', 'BOOLEAN', '活动总开关'),
(190008, 'gateway.rate.limit.qps', '200', 'gateway', 'prod', 'NUMBER', '网关全局限流QPS')
ON DUPLICATE KEY UPDATE config_value = VALUES(config_value);

-- ==================== 预置风控规则 ====================
INSERT INTO risk_rule (id, rule_code, rule_name, dimension, score_weight, condition_json, action, sort_order) VALUES
(191001, 'IP_MULTI_ACCOUNT', '同IP多账号', 'IP', 25, '{"maxAccounts":3,"windowHours":24}', 'SCORE', 1),
(191002, 'DEVICE_SWITCH', '设备频繁切换', 'DEVICE', 20, '{"maxDevices":5,"windowHours":24}', 'SCORE', 2),
(191003, 'ARBITRAGE_HEDGE', '对冲套利', 'ARBITRAGE', 40, '{"hedgeRatio":0.8}', 'REVIEW', 3),
(191004, 'BET_FREQ_HIGH', '频繁下注', 'BET_FREQ', 15, '{"maxBetsPerHour":100}', 'SCORE', 4),
(191005, 'WITHDRAW_LARGE', '大额提现', 'WITHDRAW', 30, '{"amountThreshold":50000}', 'REVIEW', 5),
(191006, 'FUND_CYCLE', '资金循环', 'FUND_CYCLE', 35, '{"cycleHours":2,"minAmount":10000}', 'REVIEW', 6)
ON DUPLICATE KEY UPDATE rule_name = VALUES(rule_name);
