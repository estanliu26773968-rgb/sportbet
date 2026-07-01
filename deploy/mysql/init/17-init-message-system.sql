-- ==================== 统一消息与通知中心 ====================
USE sportbet;

-- 1. 消息模板
CREATE TABLE IF NOT EXISTS message_template (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    template_code       VARCHAR(64)     NOT NULL COMMENT '模板编码',
    template_name       VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '模板名称',
    message_type        VARCHAR(32)     NOT NULL COMMENT 'SYSTEM|FINANCE|BET|PROMOTION|AGENT|VIP|RISK',
    title_template      VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '标题模板',
    content_template    TEXT            NOT NULL COMMENT '内容模板',
    default_channel     VARCHAR(32)     NOT NULL DEFAULT 'INBOX' COMMENT 'INBOX|WEBSOCKET|PUSH|EMAIL|SMS',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '1=启用 0=禁用',
    remark              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_mt_code (template_code),
    KEY idx_mt_type (message_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息模板';

-- 2. 消息主表
CREATE TABLE IF NOT EXISTS message (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    message_no          VARCHAR(64)     NOT NULL COMMENT '消息编号',
    template_id         BIGINT          DEFAULT NULL COMMENT '模板ID',
    message_type        VARCHAR(32)     NOT NULL COMMENT 'SYSTEM|FINANCE|BET|PROMOTION|AGENT|VIP|RISK',
    title               VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '消息标题',
    content             TEXT            NOT NULL COMMENT '消息内容',
    biz_type            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '业务子类型 recharge_success等',
    biz_order_no        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '业务订单号',
    sender_type         VARCHAR(32)     NOT NULL DEFAULT 'SYSTEM' COMMENT 'SYSTEM|ADMIN|AUTO',
    sender_id           BIGINT          DEFAULT NULL COMMENT '发送人ID',
    target_type         VARCHAR(32)     NOT NULL DEFAULT 'SINGLE' COMMENT 'SINGLE|BATCH|ALL|TAG',
    target_tag          VARCHAR(32)     NOT NULL DEFAULT '' COMMENT 'VIP|AGENT|RISK',
    target_user_ids     JSON            DEFAULT NULL COMMENT '批量用户ID列表',
    priority            TINYINT         NOT NULL DEFAULT 0 COMMENT '优先级 数值越大越优先',
    extra_json          JSON            DEFAULT NULL COMMENT '扩展信息JSON',
    scheduled_at        DATETIME        DEFAULT NULL COMMENT '延迟发送时间',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|SENT|CANCELLED',
    sent_at             DATETIME        DEFAULT NULL COMMENT '发送时间',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_msg_no (message_no),
    KEY idx_msg_type (message_type, status),
    KEY idx_msg_scheduled (status, scheduled_at),
    KEY idx_msg_create (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息主表';

-- 3. 用户消息状态
CREATE TABLE IF NOT EXISTS message_user_status (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    message_id          BIGINT          NOT NULL COMMENT '消息ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    username            VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '用户名',
    message_type        VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '消息类型',
    title               VARCHAR(255)    NOT NULL DEFAULT '' COMMENT '消息标题',
    read_status         TINYINT         NOT NULL DEFAULT 0 COMMENT '0=未读 1=已读',
    deleted             TINYINT         NOT NULL DEFAULT 0 COMMENT '0=正常 1=已删除',
    read_at             DATETIME        DEFAULT NULL COMMENT '阅读时间',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_mus_msg_user (message_id, user_id),
    KEY idx_mus_user_read (user_id, deleted, read_status, create_time),
    KEY idx_mus_user_type (user_id, message_type, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户消息状态';

-- 4. 推送日志
CREATE TABLE IF NOT EXISTS message_push_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    message_id          BIGINT          NOT NULL COMMENT '消息ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    channel             VARCHAR(32)     NOT NULL COMMENT 'INBOX|WEBSOCKET|PUSH|EMAIL|SMS',
    push_status         VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|SUCCESS|FAILED',
    error_msg           VARCHAR(512)    NOT NULL DEFAULT '' COMMENT '错误信息',
    pushed_at           DATETIME        DEFAULT NULL COMMENT '推送时间',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_mpl_msg (message_id),
    KEY idx_mpl_user (user_id, create_time),
    KEY idx_mpl_status (push_status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息推送日志';

-- 5. 广播任务
CREATE TABLE IF NOT EXISTS message_broadcast_task (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    task_no             VARCHAR(64)     NOT NULL COMMENT '任务编号',
    message_id          BIGINT          NOT NULL COMMENT '消息ID',
    target_type         VARCHAR(32)     NOT NULL COMMENT 'BATCH|ALL|TAG',
    target_tag          VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '目标标签 VIP|AGENT|RISK',
    target_ids_json     JSON            DEFAULT NULL COMMENT '目标用户ID列表JSON',
    total_count         INT             NOT NULL DEFAULT 0 COMMENT '目标总数',
    sent_count          INT             NOT NULL DEFAULT 0 COMMENT '已发送数',
    failed_count        INT             NOT NULL DEFAULT 0 COMMENT '失败数',
    cursor_offset       INT             NOT NULL DEFAULT 0 COMMENT '批量处理游标',
    scheduled_at        DATETIME        DEFAULT NULL COMMENT '计划执行时间',
    started_at          DATETIME        DEFAULT NULL COMMENT '开始时间',
    finished_at         DATETIME        DEFAULT NULL COMMENT '完成时间',
    status              VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING|PROCESSING|DONE|FAILED|CANCELLED',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_mbt_no (task_no),
    KEY idx_mbt_status (status, scheduled_at),
    KEY idx_mbt_msg (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息广播任务';

-- 6. 预置模板
INSERT INTO message_template (id, template_code, template_name, message_type, title_template, content_template, default_channel, status, remark)
VALUES
(170001, 'SYSTEM_ANNOUNCE', '系统公告', 'SYSTEM', '{{title}}', '{{content}}', 'INBOX', 1, '系统公告通用模板'),
(170002, 'FINANCE_RECHARGE_OK', '充值到账', 'FINANCE', '充值到账通知', '用户 {{username}} 充值 {{amount}} 元已到账，订单号 {{orderNo}}，时间 {{time}}', 'INBOX', 1, '充值成功通知'),
(170003, 'FINANCE_WITHDRAW_OK', '提现到账', 'FINANCE', '提现到账通知', '用户 {{username}} 提现 {{amount}} 元已到账，订单号 {{orderNo}}，时间 {{time}}', 'INBOX', 1, '提现成功通知'),
(170004, 'BET_SETTLED', '注单结算', 'BET', '注单结算通知', '您的注单 {{orderNo}} 已结算，输赢 {{amount}} 元，时间 {{time}}', 'INBOX', 1, '投注结算通知'),
(170005, 'PROMOTION_REWARD', '活动奖励', 'PROMOTION', '活动奖励到账', '恭喜您获得活动奖励 {{amount}} 元，时间 {{time}}', 'INBOX', 1, '活动奖励通知'),
(170006, 'AGENT_COMMISSION', '佣金到账', 'AGENT', '佣金到账通知', '您的代理佣金 {{amount}} 元已到账，时间 {{time}}', 'INBOX', 1, '佣金到账通知'),
(170007, 'VIP_UPGRADE', 'VIP升级', 'VIP', 'VIP等级升级', '恭喜 {{username}} 升级至 {{level}}，时间 {{time}}', 'INBOX', 1, 'VIP升级通知'),
(170008, 'VIP_REWARD', 'VIP礼金', 'VIP', 'VIP礼金到账', '您的VIP礼金 {{amount}} 元已发放，时间 {{time}}', 'INBOX', 1, 'VIP礼金通知'),
(170009, 'RISK_FREEZE', '账户风控', 'RISK', '账户安全提醒', '您的账户因风控原因已被限制，原因：{{reason}}，时间 {{time}}', 'INBOX', 1, '风控冻结通知')
ON DUPLICATE KEY UPDATE template_name = VALUES(template_name);
