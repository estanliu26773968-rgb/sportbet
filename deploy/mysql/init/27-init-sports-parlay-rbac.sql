-- Sports Moneyline & Parlay RBAC
USE sportbet;

INSERT INTO sys_permission (id, permission_code, permission_name, module, permission_type, parent_id, route_path, icon, sort_order) VALUES
(187001, 'sports', '体育管理', 'sports', 'MENU', 0, '', 'Football', 250),
(187002, 'sports:moneyline:view', '独赢盘口管理', 'sports', 'MENU', 187001, '/sports/moneyline-config', 'TrendCharts', 1),
(187003, 'sports:moneyline:edit', '独赢配置编辑', 'sports', 'BUTTON', 187002, '', '', 10),
(187004, 'sports:parlay:config', '串关配置', 'sports', 'MENU', 187001, '/sports/parlay-config', 'Setting', 2),
(187005, 'sports:parlay:config:edit', '串关配置编辑', 'sports', 'BUTTON', 187004, '', '', 10),
(187006, 'sports:parlay:order:view', '串关注单', 'sports', 'MENU', 187001, '/sports/parlay-orders', 'Tickets', 3),
(187007, 'sports:parlay:resettle', '串关重结算', 'sports', 'BUTTON', 187006, '', '', 10),
(187008, 'sports:parlay:report:view', '串关报表', 'sports', 'MENU', 187001, '/sports/parlay-report', 'DataAnalysis', 4)
ON DUPLICATE KEY UPDATE permission_name = VALUES(permission_name);

INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 198000 + p.id, 180001, p.id FROM sys_permission p WHERE p.module = 'sports'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 199000 + p.id, 180002, p.id FROM sys_permission p WHERE p.module = 'sports'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);
