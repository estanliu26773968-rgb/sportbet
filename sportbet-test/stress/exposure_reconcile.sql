-- Exposure System 对账与验收 SQL
-- 用法: mysql --host=127.0.0.1 --port=3308 -uroot -proot123 sportbet < exposure_reconcile.sql

-- 【P0-1】market/user 敞口不超 max
SELECT 'VIOLATION_market_over_max' AS check_name, COUNT(*) AS cnt
FROM market_exposure
WHERE (current_exposure + reserved_exposure) > max_exposure + 0.0001;

SELECT 'VIOLATION_user_over_max' AS check_name, COUNT(*) AS cnt
FROM user_exposure
WHERE (current_exposure + reserved_exposure) > max_exposure + 0.0001;

-- 【P0-2】幂等：同一 user+idempotent_key 不得重复 reservation
SELECT 'VIOLATION_duplicate_idempotent' AS check_name, COUNT(*) AS cnt
FROM (
    SELECT user_id, idempotent_key, COUNT(*) c
    FROM exposure_reservation
    GROUP BY user_id, idempotent_key
    HAVING c > 1
) t;

-- 【P0-3】同一 biz_order_no 不得重复 reservation
SELECT 'VIOLATION_duplicate_biz_order' AS check_name, COUNT(*) AS cnt
FROM (
    SELECT biz_order_no, COUNT(*) c
    FROM exposure_reservation
    GROUP BY biz_order_no
    HAVING c > 1
) t;

-- 【P0-4】幽灵 RESERVED：过期未释放（>10min，Scheduler 未实现时会积累）
SELECT 'WARN_stale_reserved' AS check_name, COUNT(*) AS cnt
FROM exposure_reservation
WHERE state = 'RESERVED' AND expire_at < NOW() - INTERVAL 10 MINUTE;

-- 【P0-5】PENDING 订单 vs exposure RESERVED 对齐
SELECT 'MISMATCH_pending_no_reserve' AS check_name, COUNT(*) AS cnt
FROM bet_order bo
LEFT JOIN exposure_reservation er ON er.biz_order_no = bo.order_no
WHERE bo.status = 0 AND er.id IS NULL;

SELECT 'MISMATCH_parlay_pending_no_reserve' AS check_name, COUNT(*) AS cnt
FROM sport_parlay_order po
LEFT JOIN exposure_reservation er ON er.biz_order_no = po.order_no
WHERE po.status = 'PENDING' AND er.id IS NULL;

-- 【P0-6】CANCELLED 订单 exposure 应 RELEASED
SELECT 'VIOLATION_cancelled_not_released' AS check_name, COUNT(*) AS cnt
FROM bet_order bo
JOIN exposure_reservation er ON er.biz_order_no = bo.order_no
WHERE bo.status = 4 AND er.state <> 'RELEASED';

SELECT 'VIOLATION_parlay_cancelled_not_released' AS check_name, COUNT(*) AS cnt
FROM sport_parlay_order po
JOIN exposure_reservation er ON er.biz_order_no = po.order_no
WHERE po.status = 'CANCELLED' AND er.state <> 'RELEASED';

-- 【P0-7】ACCEPTED/FROZEN 订单 exposure 应 COMMITTED
SELECT 'VIOLATION_accepted_not_committed' AS check_name, COUNT(*) AS cnt
FROM bet_order bo
JOIN exposure_reservation er ON er.biz_order_no = bo.order_no
WHERE bo.status IN (1, 2) AND er.state <> 'COMMITTED';

SELECT 'VIOLATION_parlay_accepted_not_committed' AS check_name, COUNT(*) AS cnt
FROM sport_parlay_order po
JOIN exposure_reservation er ON er.biz_order_no = po.order_no
WHERE po.status = 'ACCEPTED' AND er.state <> 'COMMITTED';

-- 汇总快照
SELECT 'SNAPSHOT_reservation_by_state' AS section, state, COUNT(*) cnt, SUM(total_liability) sum_liability
FROM exposure_reservation
GROUP BY state;

SELECT 'SNAPSHOT_user_exposure' AS section, user_id, currency,
       max_exposure, current_exposure, reserved_exposure,
       (max_exposure - current_exposure - reserved_exposure) AS available
FROM user_exposure
ORDER BY updated_at DESC LIMIT 10;

SELECT 'SNAPSHOT_market_exposure_top' AS section, odds_id, match_id,
       max_exposure, current_exposure, reserved_exposure,
       (max_exposure - current_exposure - reserved_exposure) AS available
FROM market_exposure
ORDER BY (current_exposure + reserved_exposure) DESC LIMIT 10;
