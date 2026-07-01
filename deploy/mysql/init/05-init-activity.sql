USE sportbet;

CREATE TABLE IF NOT EXISTS reward_record (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    reward_no               VARCHAR(32)     NOT NULL COMMENT '奖励单号',
    user_id                 BIGINT          NOT NULL COMMENT '用户ID',
    activity_id             BIGINT          NOT NULL COMMENT '活动ID',
    activity_record_id      BIGINT          DEFAULT NULL COMMENT '活动参与记录ID',
    reward_type             VARCHAR(32)     NOT NULL COMMENT '奖励类型',
    reward_amount           DECIMAL(18,4)   NOT NULL COMMENT '奖励金额',
    turnover_requirement    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '流水要求',
    turnover_completed      DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '已完成流水',
    status                  TINYINT         NOT NULL COMMENT '状态:0待入账|1已入账|2冻结|3已取消',
    ledger_id               BIGINT          DEFAULT NULL COMMENT '关联账变流水ID',
    biz_source              VARCHAR(32)     DEFAULT NULL COMMENT '业务来源模块',
    biz_ref                 VARCHAR(64)     DEFAULT NULL COMMENT '业务关联单号',
    claim_date              DATE            DEFAULT NULL COMMENT '领取日期',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    rewarded_at             DATETIME        DEFAULT NULL COMMENT '入账时间',
    UNIQUE KEY uk_reward_no (reward_no),
    UNIQUE KEY uk_user_activity_claim (user_id, activity_id, claim_date),
    KEY idx_reward_user (user_id),
    KEY idx_reward_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动奖励记录';

CREATE TABLE IF NOT EXISTS check_in_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    check_in_date       DATE            NOT NULL COMMENT '签到日期',
    streak_day          INT             NOT NULL COMMENT '连续签到天数',
    reward_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '签到奖励金额',
    reward_record_id    BIGINT          DEFAULT NULL COMMENT '关联奖励记录ID',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_checkin_date (user_id, check_in_date),
    KEY idx_checkin_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日签到记录';

CREATE TABLE IF NOT EXISTS turnover_statistics (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    source_type         VARCHAR(32)     NOT NULL COMMENT '流水来源类型',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    activity_id         BIGINT          DEFAULT NULL COMMENT '关联活动ID',
    daily_amount        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '当日流水',
    total_amount        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计流水',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_turnover_user_source_date_activity (user_id, source_type, stat_date, activity_id),
    KEY idx_turnover_user (user_id),
    KEY idx_turnover_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='有效投注流水统计';

INSERT INTO activity (id, activity_code, activity_name, activity_type, description, rules_json,
                      start_time, end_time, budget, used_budget, status)
VALUES (20001, 'FIRST_DEPOSIT_2026', '首充送彩金', 'FIRST_DEPOSIT',
        '首次充值满1000送88彩金',
        '{"minDeposit":1000,"bonusAmount":88,"turnoverMultiple":3}',
        '2026-01-01 00:00:00', '2027-12-31 23:59:59', 1000000.0000, 0.0000, 1)
ON DUPLICATE KEY UPDATE activity_name = VALUES(activity_name), description = VALUES(description);

INSERT INTO activity (id, activity_code, activity_name, activity_type, description, rules_json,
                      start_time, end_time, budget, used_budget, status)
VALUES (20002, 'DAILY_CHECKIN_2026', '每日签到', 'DAILY_CHECKIN',
        '连续签到奖励，断签重新累计',
        '{"rewards":[{"day":1,"amount":2},{"day":2,"amount":3},{"day":3,"amount":5},{"day":7,"amount":18}],"turnoverMultiple":1}',
        '2026-01-01 00:00:00', '2027-12-31 23:59:59', NULL, 0.0000, 1)
ON DUPLICATE KEY UPDATE activity_name = VALUES(activity_name), description = VALUES(description);

INSERT INTO activity (id, activity_code, activity_name, activity_type, description, rules_json,
                      start_time, end_time, budget, used_budget, status)
VALUES (20003, 'DEPOSIT_CASHBACK_2026', '充值返利', 'DEPOSIT_CASHBACK',
        '每日累计充值达标返利，每日仅领一次',
        '{"tiers":[{"minDeposit":1000,"rate":0.01},{"minDeposit":5000,"rate":0.02},{"minDeposit":10000,"rate":0.03}],"turnoverMultiple":1}',
        '2026-01-01 00:00:00', '2027-12-31 23:59:59', 500000.0000, 0.0000, 1)
ON DUPLICATE KEY UPDATE activity_name = VALUES(activity_name), description = VALUES(description);

INSERT INTO activity (id, activity_code, activity_name, activity_type, description, rules_json,
                      start_time, end_time, budget, used_budget, status)
VALUES (20004, 'TURNOVER_BONUS_2026', '流水活动', 'TURNOVER_BONUS',
        '有效投注流水达标自动派奖',
        '{"gameTypes":["SPORT_BET","CASINO_BET","SLOT_SPIN","LOTTERY_BET"],"periodDays":7,"tiers":[{"minTurnover":10000,"reward":50},{"minTurnover":50000,"reward":300}],"turnoverMultiple":5}',
        '2026-01-01 00:00:00', '2027-12-31 23:59:59', 2000000.0000, 0.0000, 1)
ON DUPLICATE KEY UPDATE activity_name = VALUES(activity_name), description = VALUES(description);

INSERT INTO activity (id, activity_code, activity_name, activity_type, description, rules_json,
                      start_time, end_time, budget, used_budget, status)
VALUES (20005, 'INVITE_REWARD_2026', '邀请奖励', 'INVITE_REWARD',
        '被邀请人注册并完成首充后，邀请人与被邀请人双方获奖',
        '{"inviterReward":28,"inviteeReward":18,"minInviteeDeposit":100,"turnoverMultiple":3}',
        '2026-01-01 00:00:00', '2027-12-31 23:59:59', 300000.0000, 0.0000, 1)
ON DUPLICATE KEY UPDATE activity_name = VALUES(activity_name), description = VALUES(description);
