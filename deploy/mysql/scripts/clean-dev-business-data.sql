-- =============================================================================
-- SportBet 本地开发环境 · 业务数据清理脚本
-- =============================================================================
-- 用途：清空所有业务流水/用户/订单数据，保留表结构与系统配置
-- 环境：仅限本地 Docker 开发库 sportbet（禁止用于生产）
-- 连接：mysql -h 127.0.0.1 -P 3308 -u sportbet -psportbet123 sportbet
-- =============================================================================
-- 说明：
--   1. 本库 DDL 未声明 FOREIGN KEY，但存在逻辑依赖，仍按子表→父表顺序清理
--   2. 使用 TRUNCATE（快速清空整表）；TRUNCATE 在 MySQL 中会隐式提交，不可回滚
--   3. 配置类表（支付渠道、活动定义、场馆目录等）保留行，仅重置统计字段
-- =============================================================================

USE sportbet;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
SET SESSION sql_safe_updates = 0;

-- -----------------------------------------------------------------------------
-- 第一层：结算 / 明细 / 子订单（最叶子节点）
-- -----------------------------------------------------------------------------
TRUNCATE TABLE casino_settlement;
TRUNCATE TABLE bet_detail;
TRUNCATE TABLE lottery_settlement;
TRUNCATE TABLE jackpot_record;
TRUNCATE TABLE slot_spin_record;

-- -----------------------------------------------------------------------------
-- 第二层：各业务主订单 / 会话
-- -----------------------------------------------------------------------------
TRUNCATE TABLE casino_bet_order;
TRUNCATE TABLE casino_game_session;
TRUNCATE TABLE bet_order;
TRUNCATE TABLE lottery_order;
TRUNCATE TABLE lottery_chase;
TRUNCATE TABLE slot_session;

-- -----------------------------------------------------------------------------
-- 第三层：钱包流水 / 支付 / 活动参与 / 代理报表
-- -----------------------------------------------------------------------------
TRUNCATE TABLE wallet_ledger;
TRUNCATE TABLE wallet_freeze;
TRUNCATE TABLE payment_callback;
TRUNCATE TABLE recharge_order;
TRUNCATE TABLE withdraw_order;
TRUNCATE TABLE reconciliation_record;
TRUNCATE TABLE commission_record;
TRUNCATE TABLE activity_record;
TRUNCATE TABLE reward_record;
TRUNCATE TABLE check_in_record;
TRUNCATE TABLE turnover_statistics;
TRUNCATE TABLE agent_report;
TRUNCATE TABLE agent_relation;

-- -----------------------------------------------------------------------------
-- 第四层：USDT / 区块链 / 日志
-- -----------------------------------------------------------------------------
TRUNCATE TABLE usdt_recharge;
TRUNCATE TABLE usdt_withdraw;
TRUNCATE TABLE usdt_address;
TRUNCATE TABLE blockchain_tx;
TRUNCATE TABLE login_log;
TRUNCATE TABLE operation_log;

-- -----------------------------------------------------------------------------
-- 第五层：体育赛事与盘口（测试赛事数据）
-- -----------------------------------------------------------------------------
TRUNCATE TABLE odds_info;
TRUNCATE TABLE match_info;

-- -----------------------------------------------------------------------------
-- 第六层：彩票期次开奖结果（保留期次配置可选，此处一并清空开发数据）
-- -----------------------------------------------------------------------------
TRUNCATE TABLE lottery_result;
TRUNCATE TABLE lottery_issue;

-- -----------------------------------------------------------------------------
-- 第七层：钱包账户 / 用户（核心主体）
-- -----------------------------------------------------------------------------
TRUNCATE TABLE wallet_account;
TRUNCATE TABLE user_profile;
TRUNCATE TABLE users;

-- -----------------------------------------------------------------------------
-- 第八层：代理主体（含历史遗留 agent 表）
-- 清理后如需默认代理树，请重新执行 deploy/mysql/init/04-init-agent.sql 中的 INSERT
-- -----------------------------------------------------------------------------
TRUNCATE TABLE agent_info;
TRUNCATE TABLE agent;

-- -----------------------------------------------------------------------------
-- 配置表：保留数据，仅重置运行时统计（不删行）
-- -----------------------------------------------------------------------------
UPDATE activity
SET used_budget = 0.0000
WHERE used_budget <> 0;

UPDATE casino_table
SET current_round_no = NULL,
    online_players   = 0
WHERE current_round_no IS NOT NULL OR online_players <> 0;

UPDATE slot_game
SET jackpot_pool = 0.0000
WHERE jackpot_pool <> 0;

-- 以下配置表完整保留（不执行 TRUNCATE）：
--   payment_channel   支付渠道
--   activity          活动定义（rules_json / 时间窗口）
--   casino_provider   娱乐场供应商
--   casino_table      桌台目录
--   slot_provider     老虎机供应商
--   slot_game         游戏目录

SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- 验证（可选，手动查看）
-- -----------------------------------------------------------------------------
SELECT 'users'                  AS tbl, COUNT(*) AS cnt FROM users
UNION ALL SELECT 'wallet_account',       COUNT(*) FROM wallet_account
UNION ALL SELECT 'wallet_ledger',        COUNT(*) FROM wallet_ledger
UNION ALL SELECT 'bet_order',            COUNT(*) FROM bet_order
UNION ALL SELECT 'match_info',           COUNT(*) FROM match_info
UNION ALL SELECT 'odds_info',            COUNT(*) FROM odds_info
UNION ALL SELECT 'recharge_order',       COUNT(*) FROM recharge_order
UNION ALL SELECT 'casino_bet_order',     COUNT(*) FROM casino_bet_order
UNION ALL SELECT 'activity_record',      COUNT(*) FROM activity_record
UNION ALL SELECT 'payment_channel',      COUNT(*) FROM payment_channel
UNION ALL SELECT 'activity(config)',     COUNT(*) FROM activity;

SELECT '>>> SportBet dev business data cleaned. Config tables preserved. <<<' AS status;
