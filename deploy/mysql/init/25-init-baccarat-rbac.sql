-- Baccarat admin RBAC permissions
USE sportbet;

INSERT INTO sys_permission (id, permission_code, permission_name, module, permission_type, parent_id, route_path, icon, sort_order) VALUES
(186001, 'casino', '娱乐城', 'casino', 'MENU', 0, '', 'VideoCamera', 300),
(186002, 'casino:baccarat:view', '百家乐牌桌', 'casino', 'MENU', 186001, '/casino/baccarat', 'Grid', 1),
(186003, 'casino:baccarat:table:edit', '百家乐牌桌编辑', 'casino', 'BUTTON', 186002, '', '', 10),
(186004, 'casino:baccarat:round:view', '百家乐局记录', 'casino', 'MENU', 186001, '/casino/baccarat', 'List', 2),
(186005, 'casino:baccarat:order:view', '百家乐注单', 'casino', 'MENU', 186001, '/casino/baccarat', 'Tickets', 3),
(186006, 'casino:baccarat:report:view', '百家乐报表', 'casino', 'MENU', 186001, '/casino/baccarat', 'DataAnalysis', 4),
(186007, 'casino:baccarat:risk:view', '百家乐风控', 'casino', 'MENU', 186001, '/casino/baccarat', 'Warning', 5),
(186008, 'casino:baccarat:api', '百家乐API', 'casino', 'API', 186001, '', '', 99)
ON DUPLICATE KEY UPDATE permission_name = VALUES(permission_name);

INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 196000 + p.id, 180001, p.id FROM sys_permission p WHERE p.module = 'casino'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

INSERT INTO sys_role_permission (id, role_id, permission_id)
SELECT 197000 + p.id, 180002, p.id FROM sys_permission p WHERE p.module = 'casino'
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);
