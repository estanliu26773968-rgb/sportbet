-- ==================== 统一权限系统 RBAC + 数据权限 ====================
USE sportbet;

-- 1. 角色表
CREATE TABLE IF NOT EXISTS sys_role (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    role_code           VARCHAR(64)     NOT NULL COMMENT '角色编码',
    role_name           VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '角色名称',
    role_type           VARCHAR(32)     NOT NULL DEFAULT 'SYSTEM' COMMENT '角色类型：SYSTEM系统内置|CUSTOM自定义',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序序号',
    remark              VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '备注说明',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_sr_code (role_code),
    KEY idx_sr_status (status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

-- 2. 权限点表（含菜单）
CREATE TABLE IF NOT EXISTS sys_permission (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    permission_code     VARCHAR(128)    NOT NULL COMMENT '权限编码',
    permission_name     VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '权限名称',
    module              VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '所属业务模块',
    permission_type     VARCHAR(16)     NOT NULL DEFAULT 'API' COMMENT '权限类型：MENU菜单|BUTTON按钮|API接口',
    parent_id           BIGINT          NOT NULL DEFAULT 0 COMMENT '父级权限ID，0为顶级',
    route_path          VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '前端路由路径',
    icon                VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '菜单图标标识',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序序号',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_sp_code (permission_code),
    KEY idx_sp_module (module, permission_type),
    KEY idx_sp_parent (parent_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统权限点表';

-- 3. 角色-权限关联
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    role_id             BIGINT          NOT NULL COMMENT '角色ID',
    permission_id       BIGINT          NOT NULL COMMENT '权限点ID',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_srp_role_perm (role_id, permission_id),
    KEY idx_srp_perm (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- 4. 用户-角色关联
CREATE TABLE IF NOT EXISTS sys_user_role (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    role_id             BIGINT          NOT NULL COMMENT '角色ID',
    is_primary          TINYINT         NOT NULL DEFAULT 0 COMMENT '是否主角色：1=是 0=否',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_sur_user_role (user_id, role_id),
    KEY idx_sur_role (role_id),
    KEY idx_sur_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- 5. 数据权限配置
CREATE TABLE IF NOT EXISTS sys_data_scope (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    role_id             BIGINT          NOT NULL COMMENT '角色ID',
    resource_type       VARCHAR(32)     NOT NULL COMMENT '资源类型：USER会员|AGENT代理|FINANCE财务|VIP贵宾|RISK风控|ALL全部',
    scope_type          VARCHAR(32)     NOT NULL DEFAULT 'ALL' COMMENT '数据范围：ALL全部|SELF本人|DEPT部门|AGENT_LINE代理线|VIP_LEVEL贵宾等级|CUSTOM自定义',
    scope_value         JSON            DEFAULT NULL COMMENT '范围值JSON：代理ID/贵宾等级/部门ID等',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=启用 0=禁用',
    create_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_sds_role_resource (role_id, resource_type),
    KEY idx_sds_scope (scope_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据权限配置表';

-- ==================== 预置角色 ====================
INSERT INTO sys_role (id, role_code, role_name, role_type, status, sort_order, remark) VALUES
(180001, 'SUPER_ADMIN', '超级管理员', 'SYSTEM', 1, 1, '拥有全部权限'),
(180002, 'ADMIN', '平台管理员', 'SYSTEM', 1, 2, '平台管理'),
(180003, 'FINANCE', '财务', 'SYSTEM', 1, 3, '财务审核与报表'),
(180004, 'RISK', '风控', 'SYSTEM', 1, 4, '风控监控与审核'),
(180005, 'OPERATOR', '运营', 'SYSTEM', 1, 5, '运营配置与活动'),
(180006, 'AUDITOR', '审计', 'SYSTEM', 1, 6, '只读审计'),
(180007, 'CUSTOMER_SERVICE', '客服', 'SYSTEM', 1, 7, '客服查询')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- ==================== 预置权限点 ====================
INSERT INTO sys_permission (id, permission_code, permission_name, module, permission_type, parent_id, route_path, icon, sort_order) VALUES
-- 系统管理
(181001, 'system', '系统管理', 'system', 'MENU', 0, '', 'Setting', 900),
(181002, 'system:user:view', '用户管理', 'system', 'MENU', 181001, '/system/user-role', 'User', 1),
(181003, 'system:role:view', '角色管理', 'system', 'MENU', 181001, '/system/role', 'UserFilled', 2),
(181004, 'system:permission:view', '权限管理', 'system', 'MENU', 181001, '/system/permission', 'Lock', 3),
(181005, 'system:datascope:view', '数据权限', 'system', 'MENU', 181001, '/system/data-scope', 'Filter', 4),
(181006, 'system:role:edit', '角色编辑', 'system', 'BUTTON', 181003, '', '', 10),
(181007, 'system:permission:edit', '权限编辑', 'system', 'BUTTON', 181004, '', '', 10),
(181008, 'system:datascope:edit', '数据权限编辑', 'system', 'BUTTON', 181005, '', '', 10),
(181009, 'system:user:edit', '用户角色分配', 'system', 'BUTTON', 181002, '', '', 10),
-- 财务
(182001, 'finance', '财务管理', 'finance', 'MENU', 0, '', 'Money', 100),
(182002, 'finance:dashboard:view', '财务中心', 'finance', 'MENU', 182001, '/finance/dashboard', 'DataAnalysis', 1),
(182003, 'finance:recharge:view', '充值审核', 'finance', 'MENU', 182001, '/finance/recharge-audit', 'Money', 2),
(182004, 'finance:recharge:audit', '充值审核操作', 'finance', 'BUTTON', 182003, '', '', 10),
(182005, 'finance:withdraw:view', '提现审核', 'finance', 'MENU', 182001, '/finance/withdraw-audit', 'CreditCard', 3),
(182006, 'finance:withdraw:audit', '提现审核操作', 'finance', 'BUTTON', 182005, '', '', 10),
(182007, 'finance:withdraw:payout', '提现打款', 'finance', 'BUTTON', 182005, '', '', 11),
(182008, 'finance:adjust:view', '人工加减款', 'finance', 'MENU', 182001, '/finance/manual-adjust', 'Edit', 4),
(182009, 'finance:adjust:apply', '加减款申请', 'finance', 'BUTTON', 182008, '', '', 10),
(182010, 'finance:adjust:approve', '加减款审批', 'finance', 'BUTTON', 182008, '', '', 11),
(182011, 'finance:ledger:view', '财务流水', 'finance', 'MENU', 182001, '/finance/ledger', 'List', 5),
(182012, 'finance:report:view', '财务报表', 'finance', 'MENU', 182001, '/finance/daily-report', 'Calendar', 6),
(182013, 'finance:risk:view', '风险监控', 'finance', 'MENU', 182001, '/finance/risk-monitor', 'Warning', 7),
-- 运营
(183001, 'operation', '运营管理', 'operation', 'MENU', 0, '', 'Operation', 200),
(183002, 'dashboard:view', '数据驾驶舱', 'dashboard', 'MENU', 183001, '/operation/analytics-dashboard', 'Monitor', 1),
(183003, 'message:center:view', '消息中心', 'message', 'MENU', 183001, '/operation/message-center', 'Message', 2),
(183004, 'message:template:edit', '消息模板', 'message', 'MENU', 183001, '/operation/message-template', 'Document', 3),
(183005, 'message:send', '发送消息', 'message', 'BUTTON', 183003, '/operation/message-send', '', 10),
(183006, 'vip:config:view', 'VIP配置', 'vip', 'MENU', 183001, '/operation/vip-config', 'Medal', 4),
(183007, 'vip:config:edit', 'VIP配置编辑', 'vip', 'BUTTON', 183006, '', '', 10),
(183008, 'vip:reward:view', 'VIP礼金审核', 'vip', 'MENU', 183001, '/operation/vip-reward-audit', 'Present', 5),
(183009, 'vip:reward:issue', 'VIP礼金发放', 'vip', 'BUTTON', 183008, '', '', 10),
(183010, 'agent:commission:view', '佣金审核', 'agent', 'MENU', 183001, '/operation/agent-commission-audit', 'Coin', 6),
(183011, 'agent:commission:issue', '佣金发放', 'agent', 'BUTTON', 183010, '', '', 10),
(183012, 'operation:account:view', '账变列表', 'operation', 'MENU', 183001, '/operation/account-change', 'List', 7),
(183013, 'operation:reward:view', '奖励审核', 'operation', 'MENU', 183001, '/operation/promotion-reward-audit', 'Present', 8),
(183014, 'operation:reward:issue', '奖励发放', 'operation', 'BUTTON', 183013, '', '', 10),
-- 会员
(184001, 'member', '会员管理', 'member', 'MENU', 0, '', 'User', 50),
(184002, 'member:view', '会员列表', 'member', 'MENU', 184001, '/member', 'User', 1),
(184003, 'member:edit', '会员操作', 'member', 'BUTTON', 184002, '', '', 10),
-- 审计只读
(185001, 'audit:view', '审计查看', 'audit', 'API', 0, '', '', 999)
ON DUPLICATE KEY UPDATE permission_name = VALUES(permission_name);

-- ==================== 角色权限分配 ====================
-- SUPER_ADMIN: 全部权限
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 190000 + p.id, 180001, p.id FROM sys_permission p
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- ADMIN: 除超级管理外全部
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 191000 + p.id, 180002, p.id FROM sys_permission p WHERE p.permission_code != 'system:datascope:edit'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- FINANCE
INSERT INTO sys_role_permission (id, role_id, permission_id) VALUES
(192001, 180003, 182001), (192002, 180003, 182002), (192003, 180003, 182003), (192004, 180003, 182004),
(192005, 180003, 182005), (192006, 180003, 182006), (192007, 180003, 182007), (192008, 180003, 182010),
(192009, 180003, 182011), (192010, 180003, 182012), (192011, 180003, 182013), (192012, 180003, 183010),
(192013, 180003, 183011), (192014, 180003, 183012), (192015, 180003, 185001)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- RISK
INSERT INTO sys_role_permission (id, role_id, permission_id) VALUES
(193001, 180004, 182013), (193002, 180004, 183012), (193003, 180004, 183002), (193004, 180004, 184002),
(193005, 180004, 185001), (193006, 180004, 183008)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- OPERATOR
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 194000 + p.id, 180005, p.id FROM sys_permission p
WHERE p.module IN ('operation','dashboard','message','vip','agent','member') AND p.permission_type IN ('MENU','BUTTON')
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- AUDITOR: 只读
INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 195000 + p.id, 180006, p.id FROM sys_permission p
WHERE p.permission_type = 'MENU' OR p.permission_code = 'audit:view'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- CUSTOMER_SERVICE
INSERT INTO sys_role_permission (id, role_id, permission_id) VALUES
(196001, 180007, 184002), (196002, 180007, 183003), (196003, 180007, 185001)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- ==================== 数据权限默认配置 ====================
INSERT INTO sys_data_scope (id, role_id, resource_type, scope_type, scope_value) VALUES
(197001, 180001, 'ALL', 'ALL', NULL),
(197002, 180002, 'ALL', 'ALL', NULL),
(197003, 180003, 'FINANCE', 'ALL', NULL),
(197004, 180003, 'AGENT', 'AGENT_LINE', NULL),
(197005, 180004, 'RISK', 'ALL', NULL),
(197006, 180004, 'USER', 'ALL', NULL),
(197007, 180005, 'ALL', 'ALL', NULL),
(197008, 180006, 'ALL', 'ALL', NULL),
(197009, 180007, 'USER', 'SELF', NULL),
(197010, 180007, 'VIP', 'VIP_LEVEL', '["VIP0","VIP1","VIP2"]')
ON DUPLICATE KEY UPDATE scope_type = VALUES(scope_type);
