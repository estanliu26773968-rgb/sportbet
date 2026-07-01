-- ============================================================
-- SportBet 生产级资金对账 SQL（Go-Live Financial Audit）
-- 兼容 Phase 1–9：MQ + Outbox + Ledger 强一致模型
-- 执行：mysql -usportbet -p sportbet < 22-financial-reconciliation.sql
-- ============================================================
USE sportbet;

-- ============================================================
-- 一、资金一致性模型校验
-- wallet_balance = ledger_derived_available
-- frozen_balance  = ledger_derived_frozen = active_freeze_sum
-- ============================================================

-- 1.1 钱包余额 vs 最新 Ledger 快照（逐账户）
SELECT 'CHECK_1_1_WALLET_VS_LAST_LEDGER' AS check_id,
       wa.id AS account_id,
       wa.user_id,
       wa.available_balance,
       wl.after_available AS ledger_after_available,
       wa.frozen_balance,
       wl.after_frozen AS ledger_after_frozen,
       (wa.available_balance - wl.after_available) AS available_diff,
       (wa.frozen_balance - wl.after_frozen) AS frozen_diff,
       CASE
           WHEN ABS(wa.available_balance - wl.after_available) < 0.0001
            AND ABS(wa.frozen_balance - wl.after_frozen) < 0.0001 THEN 'OK'
           ELSE 'MISMATCH'
       END AS status
FROM wallet_account wa
LEFT JOIN (
    SELECT account_id, after_available, after_frozen,
           ROW_NUMBER() OVER (PARTITION BY account_id ORDER BY created_at DESC, id DESC) AS rn
    FROM wallet_ledger
) wl ON wa.id = wl.account_id AND wl.rn = 1
WHERE wl.account_id IS NOT NULL
  AND (ABS(wa.available_balance - wl.after_available) >= 0.0001
    OR ABS(wa.frozen_balance - wl.after_frozen) >= 0.0001);

-- 1.2 Ledger 推导可用余额（方向汇总）vs wallet_account
-- IN:+available  FREEZE:-available  UNFREEZE:+available
-- OUT(影响可用):-amount（before_available <> after_available）
SELECT 'CHECK_1_2_LEDGER_SUM_VS_WALLET' AS check_id,
       wa.user_id,
       wa.id AS account_id,
       wa.available_balance,
       COALESCE(ld.ledger_available, 0) AS ledger_derived_available,
       (wa.available_balance - COALESCE(ld.ledger_available, 0)) AS balance_diff,
       CASE WHEN ABS(wa.available_balance - COALESCE(ld.ledger_available, 0)) < 0.0001 THEN 'OK' ELSE 'MISMATCH' END AS status
FROM wallet_account wa
LEFT JOIN (
    SELECT account_id,
           SUM(CASE direction
               WHEN 'IN' THEN amount
               WHEN 'FREEZE' THEN -amount
               WHEN 'UNFREEZE' THEN amount
               WHEN 'OUT' THEN CASE WHEN before_available <> after_available THEN -amount ELSE 0 END
               ELSE 0
           END) AS ledger_available
    FROM wallet_ledger
    GROUP BY account_id
) ld ON wa.id = ld.account_id
WHERE ABS(wa.available_balance - COALESCE(ld.ledger_available, 0)) >= 0.0001;

-- 1.3 人工调账（MANUAL_ADJUST）一致性
SELECT 'CHECK_1_3_MANUAL_ADJUST' AS check_id,
       wl.user_id,
       wl.biz_order_no,
       wl.amount,
       acl.amount AS account_change_amount,
       CASE WHEN acl.id IS NULL THEN 'LEDGER_MISSING_ACL' ELSE 'OK' END AS status
FROM wallet_ledger wl
LEFT JOIN account_change_log acl
  ON acl.related_order_no = wl.biz_order_no AND acl.user_id = wl.user_id
WHERE wl.biz_type = 'MANUAL_ADJUST'
  AND acl.id IS NULL;

-- ============================================================
-- 二、Ledger 对账规则（用户维度）
-- ledger_net + frozen_ledger = wallet total
-- ============================================================

SELECT 'CHECK_2_USER_LEDGER_RECON' AS check_id,
       u.user_id,
       wa.available_balance,
       wa.frozen_balance,
       (wa.available_balance + wa.frozen_balance) AS wallet_total,
       COALESCE(ls.ledger_in, 0) AS ledger_in_sum,
       COALESCE(ls.ledger_out_avail, 0) AS ledger_out_avail_sum,
       COALESCE(ls.ledger_freeze_net, 0) AS ledger_freeze_net,
       (COALESCE(ls.ledger_in, 0) - COALESCE(ls.ledger_out_avail, 0)) AS ledger_net_available,
       (wa.available_balance - (COALESCE(ls.ledger_in, 0) - COALESCE(ls.ledger_out_avail, 0) - COALESCE(ls.ledger_freeze_net, 0) + COALESCE(ls.ledger_unfreeze_net, 0))) AS balance_diff,
       CASE WHEN ABS(wa.available_balance - (COALESCE(ls.ledger_in, 0) - COALESCE(ls.ledger_out_avail, 0) - COALESCE(ls.ledger_freeze_net, 0) + COALESCE(ls.ledger_unfreeze_net, 0))) < 0.0001
            THEN 'OK' ELSE 'MISMATCH' END AS status
FROM (SELECT DISTINCT user_id FROM wallet_account) u
JOIN wallet_account wa ON wa.user_id = u.user_id AND wa.account_type = 'FIAT' AND wa.currency = 'CNY'
LEFT JOIN (
    SELECT user_id,
           SUM(CASE WHEN direction = 'IN' THEN amount ELSE 0 END) AS ledger_in,
           SUM(CASE WHEN direction = 'OUT' AND before_available <> after_available THEN amount ELSE 0 END) AS ledger_out_avail,
           SUM(CASE WHEN direction = 'FREEZE' THEN amount ELSE 0 END) AS ledger_freeze_net,
           SUM(CASE WHEN direction = 'UNFREEZE' THEN amount ELSE 0 END) AS ledger_unfreeze_net
    FROM wallet_ledger
    GROUP BY user_id
) ls ON ls.user_id = u.user_id
HAVING status = 'MISMATCH';

-- ============================================================
-- 三、Outbox 一致性验证
-- ============================================================

SELECT 'CHECK_3_OUTBOX_PENDING' AS check_id,
       COUNT(1) AS pending_count,
       CASE WHEN COUNT(1) = 0 THEN 'OK' ELSE 'HIGH' END AS severity,
       CASE WHEN COUNT(1) = 0 THEN 'OK' ELSE 'MISMATCH' END AS status
FROM event_outbox WHERE status = 'PENDING';

SELECT 'CHECK_3_OUTBOX_FAILED' AS check_id,
       COUNT(1) AS failed_count,
       CASE WHEN COUNT(1) = 0 THEN 'OK' ELSE 'CRITICAL' END AS severity,
       CASE WHEN COUNT(1) = 0 THEN 'OK' ELSE 'MISMATCH' END AS status
FROM event_outbox WHERE status = 'FAILED';

SELECT 'CHECK_3_OUTBOX_STALE' AS check_id,
       id, aggregate_id, event_type, status,
       TIMESTAMPDIFF(SECOND, create_time, NOW()) AS age_seconds,
       'CRITICAL' AS severity,
       'MISMATCH' AS status
FROM event_outbox
WHERE status = 'PENDING'
  AND create_time < DATE_SUB(NOW(), INTERVAL 60 SECOND);

SELECT 'CHECK_3_OUTBOX_SLOW_PUBLISH' AS check_id,
       id, aggregate_id, event_type,
       TIMESTAMPDIFF(SECOND, create_time, published_at) AS publish_seconds,
       CASE WHEN TIMESTAMPDIFF(SECOND, create_time, published_at) > 60 THEN 'HIGH' ELSE 'OK' END AS severity
FROM event_outbox
WHERE status = 'PUBLISHED'
  AND published_at IS NOT NULL
  AND TIMESTAMPDIFF(SECOND, create_time, published_at) > 60
ORDER BY publish_seconds DESC
LIMIT 50;

-- ============================================================
-- 四、MQ 幂等验证
-- ============================================================

-- 4.1 重复消费记录（uk 应阻止，此查询应为空）
SELECT 'CHECK_4_MQ_DUPLICATE_CONSUME' AS check_id,
       message_id, queue_name, COUNT(1) AS dup_count,
       'CRITICAL' AS severity, 'MISMATCH' AS status
FROM mq_consume_log
GROUP BY message_id, queue_name
HAVING COUNT(1) > 1;

-- 4.2 Ledger 幂等键重复（biz_type + biz_order_no + direction 唯一）
SELECT 'CHECK_4_LEDGER_DUPLICATE' AS check_id,
       biz_type, biz_order_no, direction, COUNT(1) AS dup_count,
       'CRITICAL' AS severity, 'MISMATCH' AS status
FROM wallet_ledger
GROUP BY biz_type, biz_order_no, direction
HAVING COUNT(1) > 1;

-- 4.3 MQ 消费失败
SELECT 'CHECK_4_MQ_FAILED' AS check_id,
       queue_name, COUNT(1) AS failed_count,
       CASE WHEN COUNT(1) = 0 THEN 'OK' ELSE 'HIGH' END AS severity
FROM mq_consume_log
WHERE status = 'FAILED'
  AND create_time > DATE_SUB(NOW(), INTERVAL 24 HOUR)
GROUP BY queue_name;

-- ============================================================
-- 五、下注资金链路验证
-- ============================================================

-- 5.1 PENDING 超时未流转（>15秒）— 丢单风险
SELECT 'CHECK_5_PENDING_STUCK' AS check_id,
       bo.order_no, bo.user_id, bo.total_stake, bo.status, bo.created_at,
       TIMESTAMPDIFF(SECOND, bo.created_at, NOW()) AS age_seconds,
       'CRITICAL' AS severity, 'MISMATCH' AS status
FROM bet_order bo
WHERE bo.status = 0
  AND bo.created_at < DATE_SUB(NOW(), INTERVAL 15 SECOND);

-- 5.2 FROZEN 订单必须有 FREEZE ledger
SELECT 'CHECK_5_FROZEN_NO_LEDGER' AS check_id,
       bo.order_no, bo.user_id, bo.total_stake, bo.freeze_ledger_id,
       'CRITICAL' AS severity, 'MISMATCH' AS status
FROM bet_order bo
LEFT JOIN wallet_ledger wl
  ON wl.biz_order_no = bo.order_no AND wl.biz_type = 'SPORT_BET' AND wl.direction = 'FREEZE'
WHERE bo.status = 1
  AND wl.id IS NULL;

-- 5.3 跳过 FROZEN 直接 SETTLED（不应存在未冻结结算）
SELECT 'CHECK_5_SKIP_FROZEN' AS check_id,
       bo.order_no, bo.user_id, bo.status, bo.freeze_ledger_id,
       'CRITICAL' AS severity, 'MISMATCH' AS status
FROM bet_order bo
WHERE bo.status = 2
  AND bo.freeze_ledger_id IS NULL;

-- 5.4 bet_order 冻结金额 vs wallet_freeze vs ledger FREEZE
SELECT 'CHECK_5_BET_FREEZE_AMOUNT' AS check_id,
       bo.order_no, bo.user_id,
       bo.total_stake AS bet_stake,
       wl.amount AS ledger_freeze_amount,
       wf.amount AS freeze_record_amount,
       (bo.total_stake - wl.amount) AS bet_diff,
       CASE WHEN ABS(bo.total_stake - wl.amount) < 0.0001 THEN 'OK' ELSE 'MISMATCH' END AS status
FROM bet_order bo
JOIN wallet_ledger wl ON wl.biz_order_no = bo.order_no AND wl.biz_type = 'SPORT_BET' AND wl.direction = 'FREEZE'
LEFT JOIN wallet_freeze wf ON wf.biz_order_no = bo.order_no AND wf.biz_type = 'SPORT_BET'
WHERE bo.status IN (1, 2)
  AND ABS(bo.total_stake - wl.amount) >= 0.0001;

-- 5.5 Outbox → bet_order 链路完整性
SELECT 'CHECK_5_OUTBOX_BET_MISSING' AS check_id,
       eo.aggregate_id AS order_no, eo.event_type, eo.status,
       bo.id AS bet_id,
       'HIGH' AS severity,
       CASE WHEN bo.id IS NULL THEN 'MISMATCH' ELSE 'OK' END AS status
FROM event_outbox eo
LEFT JOIN bet_order bo ON bo.order_no = eo.aggregate_id
WHERE eo.aggregate_type = 'BET_ORDER'
  AND eo.event_type = 'WALLET_FREEZE'
  AND bo.id IS NULL;

-- ============================================================
-- 六、每日对账汇总（wallet vs ledger vs bet vs frozen）
-- ============================================================

SELECT 'RECON_DAILY_USER' AS report_type,
       wa.user_id,
       wa.available_balance,
       wa.frozen_balance,
       COALESCE(bet.active_frozen_stake, 0) AS active_bet_frozen,
       COALESCE(ld.ledger_available_derived, 0) AS ledger_available_derived,
       (wa.available_balance - COALESCE(ld.ledger_available_derived, 0)) AS balance_diff,
       (wa.frozen_balance - COALESCE(bet.active_frozen_stake, 0)) AS frozen_diff,
       COALESCE(bet.active_bet_stake, 0) AS active_bet_stake,
       CASE
           WHEN ABS(wa.available_balance - COALESCE(ld.ledger_available_derived, 0)) < 0.0001
            AND ABS(wa.frozen_balance - COALESCE(bet.active_frozen_stake, 0)) < 0.0001 THEN 'OK'
           ELSE 'MISMATCH'
       END AS status
FROM wallet_account wa
LEFT JOIN (
    SELECT user_id,
           SUM(CASE direction
               WHEN 'IN' THEN amount WHEN 'FREEZE' THEN -amount
               WHEN 'UNFREEZE' THEN amount
               WHEN 'OUT' THEN CASE WHEN before_available <> after_available THEN -amount ELSE 0 END
               ELSE 0 END) AS ledger_available_derived
    FROM wallet_ledger GROUP BY user_id
) ld ON ld.user_id = wa.user_id
LEFT JOIN (
    SELECT user_id,
           SUM(CASE WHEN status = 1 THEN total_stake ELSE 0 END) AS active_frozen_stake,
           SUM(CASE WHEN status IN (0, 1) THEN total_stake ELSE 0 END) AS active_bet_stake
    FROM bet_order GROUP BY user_id
) bet ON bet.user_id = wa.user_id
WHERE wa.account_type = 'FIAT' AND wa.currency = 'CNY';

-- ============================================================
-- 七、异常检测汇总
-- ============================================================

SELECT 'ALERT_SUMMARY' AS report_type,
       (SELECT COUNT(1) FROM event_outbox WHERE status = 'PENDING') AS outbox_pending,
       (SELECT COUNT(1) FROM event_outbox WHERE status = 'FAILED') AS outbox_failed,
       (SELECT COUNT(1) FROM event_outbox WHERE status = 'PENDING' AND create_time < DATE_SUB(NOW(), INTERVAL 60 SECOND)) AS outbox_stale_60s,
       (SELECT COUNT(1) FROM bet_order WHERE status = 0 AND created_at < DATE_SUB(NOW(), INTERVAL 15 SECOND)) AS bet_pending_stuck,
       (SELECT COUNT(1) FROM (
           SELECT biz_type, biz_order_no, direction FROM wallet_ledger
           GROUP BY biz_type, biz_order_no, direction HAVING COUNT(1) > 1
       ) t) AS ledger_duplicate,
       (SELECT COUNT(1) FROM mq_consume_log WHERE status = 'FAILED' AND create_time > DATE_SUB(NOW(), INTERVAL 1 HOUR)) AS mq_failed_1h;
