-- Sample operation logs for audit module development / demo
USE sportbet;

INSERT INTO operation_log (id, operator_id, operator_name, module, action, target_type, target_id, request_method, request_url, request_params, response_code, ip, duration_ms, created_at)
SELECT * FROM (
    SELECT 920001 AS id, 10001 AS operator_id, 'test001' AS operator_name, 'AUTH' AS module, 'LOGIN' AS action, 'ADMIN' AS target_type, '10001' AS target_id, 'POST' AS request_method, '/api/auth/login' AS request_url, NULL AS request_params, 0 AS response_code, '127.0.0.1' AS ip, 120 AS duration_ms, NOW() - INTERVAL 2 DAY AS created_at
    UNION ALL
    SELECT 920002, 10001, 'test001', 'WITHDRAW', 'AUDIT_APPROVE', 'WITHDRAW_ORDER', 'WD20250608001', 'POST', '/api/admin/withdraw/audit', '{"userId":20001,"remark":"审核通过"}', 0, '127.0.0.1', 85, NOW() - INTERVAL 1 DAY
    UNION ALL
    SELECT 920003, 10001, 'test001', 'WALLET', 'ADJUST', 'USER', '20001', 'POST', '/api/admin/wallet/adjust', '{"userId":20001,"amount":100,"direction":"IN","reason":"活动补偿"}', 0, '127.0.0.1', 95, NOW() - INTERVAL 12 HOUR
    UNION ALL
    SELECT 920004, 10002, 'operator001', 'WITHDRAW', 'AUDIT_REJECT', 'WITHDRAW_ORDER', 'WD20250608002', 'POST', '/api/admin/withdraw/audit', '{"userId":20002,"remark":"资料不符"}', 0, '192.168.1.10', 70, NOW() - INTERVAL 6 HOUR
    UNION ALL
    SELECT 920005, 10001, 'test001', 'SYSTEM', 'SAVE', 'SYSTEM_CONFIG', 'ODDS', 'POST', '/api/admin/system/config', '{"configKey":"ODDS"}', 0, '127.0.0.1', 45, NOW() - INTERVAL 2 HOUR
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM operation_log WHERE id = 920001);
