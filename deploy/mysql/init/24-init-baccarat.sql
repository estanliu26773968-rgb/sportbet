-- SportBet Baccarat Module DDL + Seed
USE sportbet;

-- ==================== 百家乐牌桌 ====================
CREATE TABLE IF NOT EXISTS baccarat_table (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    table_code          VARCHAR(32)     NOT NULL COMMENT '桌台编码',
    table_name          VARCHAR(64)     NOT NULL COMMENT '桌台名称',
    table_type          VARCHAR(32)     NOT NULL DEFAULT 'CLASSIC' COMMENT '桌台类型：CLASSIC/SPEED/FLAGSHIP',
    hall_code           VARCHAR(32)     NOT NULL DEFAULT 'MAIN' COMMENT '厅别编码',
    min_bet             DECIMAL(18,4)   NOT NULL DEFAULT 10.0000 COMMENT '单注最低限额',
    max_bet             DECIMAL(18,4)   NOT NULL DEFAULT 5000.0000 COMMENT '单注最高限额',
    bet_limit_json      JSON            DEFAULT NULL COMMENT '各玩法限红配置',
    dealer_name         VARCHAR(64)     DEFAULT NULL COMMENT '荷官姓名',
    current_round_no    VARCHAR(32)     DEFAULT NULL COMMENT '当前局号',
    online_players      INT             NOT NULL DEFAULT 0 COMMENT '在线玩家数',
    stream_url          VARCHAR(256)    DEFAULT NULL COMMENT '视频直播地址',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '桌台状态：0维护 1开放 2关闭',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by          VARCHAR(64)     DEFAULT 'system' COMMENT '创建人',
    updated_by          VARCHAR(64)     DEFAULT 'system' COMMENT '更新人',
    UNIQUE KEY uk_baccarat_table_code (tenant_id, table_code),
    KEY idx_baccarat_table_tenant (tenant_id, status, table_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='百家乐牌桌';

-- ==================== 百家乐局 ====================
CREATE TABLE IF NOT EXISTS baccarat_round (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    round_no            VARCHAR(32)     NOT NULL COMMENT '局号',
    shoe_no             INT             NOT NULL DEFAULT 1 COMMENT '靴号',
    round_index         INT             NOT NULL DEFAULT 1 COMMENT '靴内局序',
    status              VARCHAR(32)     NOT NULL DEFAULT 'BETTING' COMMENT '局状态：BETTING/CLOSING/DEALING/SETTLING/COMPLETE/CANCELLED',
    bet_seconds         INT             NOT NULL DEFAULT 25 COMMENT '下注倒计时秒数',
    countdown_end_at    DATETIME        DEFAULT NULL COMMENT '下注截止时刻',
    banker_point        TINYINT         DEFAULT NULL COMMENT '庄家点数',
    player_point        TINYINT         DEFAULT NULL COMMENT '闲家点数',
    result              VARCHAR(32)     DEFAULT NULL COMMENT '局结果：BANKER/PLAYER/TIE',
    banker_pair         TINYINT         NOT NULL DEFAULT 0 COMMENT '庄对标志：0否 1是',
    player_pair         TINYINT         NOT NULL DEFAULT 0 COMMENT '闲对标志：0否 1是',
    lucky_six           TINYINT         NOT NULL DEFAULT 0 COMMENT '幸运6标志：0否 1是',
    cards_json          JSON            DEFAULT NULL COMMENT '发牌明细JSON',
    total_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '本局总投注额',
    total_payout_amount DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '本局总派彩额',
    bettor_count        INT             NOT NULL DEFAULT 0 COMMENT '本局投注人数',
    started_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开局时间',
    betting_closed_at   DATETIME        DEFAULT NULL COMMENT '封盘时间',
    dealt_at            DATETIME        DEFAULT NULL COMMENT '发牌完成时间',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算完成时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_baccarat_round (tenant_id, table_id, round_no),
    KEY idx_baccarat_round_table (table_id, status),
    KEY idx_baccarat_round_settled (settled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='百家乐局';

-- ==================== 百家乐注单 ====================
CREATE TABLE IF NOT EXISTS baccarat_bet_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '注单号',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    round_id            BIGINT          NOT NULL COMMENT '局ID',
    round_no            VARCHAR(32)     NOT NULL COMMENT '局号',
    bet_areas_json      JSON            NOT NULL COMMENT '投注区域明细[{area,amount}]',
    total_stake         DECIMAL(18,4)   NOT NULL COMMENT '总投注额',
    win_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '中奖派彩额',
    net_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '净盈亏额',
    status              TINYINT         NOT NULL DEFAULT 0 COMMENT '注单状态：0待处理 1已冻结 2已结算 3已取消',
    settle_result       VARCHAR(16)     DEFAULT NULL COMMENT '结算结果：WIN/LOSE/PUSH',
    freeze_ledger_id    BIGINT          DEFAULT NULL COMMENT '冻结账变流水ID',
    settle_ledger_id    BIGINT          DEFAULT NULL COMMENT '结算账变流水ID',
    idempotent_key      VARCHAR(64)     NOT NULL COMMENT '幂等键',
    client_ip           VARCHAR(64)     DEFAULT NULL COMMENT '客户端IP',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_baccarat_order_no (order_no),
    UNIQUE KEY uk_baccarat_idem (user_id, idempotent_key),
    UNIQUE KEY uk_baccarat_user_round (user_id, round_id),
    KEY idx_baccarat_bet_user (user_id, created_at),
    KEY idx_baccarat_bet_round (round_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='百家乐注单';

-- ==================== 发牌记录 ====================
CREATE TABLE IF NOT EXISTS baccarat_card_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    round_id            BIGINT          NOT NULL COMMENT '局ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    round_no            VARCHAR(32)     NOT NULL COMMENT '局号',
    side                VARCHAR(16)     NOT NULL COMMENT '发牌方：BANKER/PLAYER',
    card_index          TINYINT         NOT NULL COMMENT '牌序：1/2/3',
    suit                VARCHAR(8)      NOT NULL COMMENT '花色：S/H/D/C',
    `rank`              VARCHAR(4)      NOT NULL COMMENT '牌面：A-9/T/J/Q/K',
    point_value         TINYINT         NOT NULL COMMENT '百家乐点数值',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_baccarat_card_round (round_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='百家乐发牌记录';

-- ==================== 结算记录 ====================
CREATE TABLE IF NOT EXISTS baccarat_settlement_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    settlement_no       VARCHAR(32)     NOT NULL COMMENT '结算单号',
    order_id            BIGINT          NOT NULL COMMENT '注单ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '注单号',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    round_id            BIGINT          NOT NULL COMMENT '局ID',
    round_no            VARCHAR(32)     NOT NULL COMMENT '局号',
    game_result         VARCHAR(32)     NOT NULL COMMENT '游戏结果',
    total_stake         DECIMAL(18,4)   NOT NULL COMMENT '总投注额',
    total_payout        DECIMAL(18,4)   NOT NULL COMMENT '总派彩额',
    net_amount          DECIMAL(18,4)   NOT NULL COMMENT '净盈亏额',
    settle_result       VARCHAR(16)     NOT NULL COMMENT '结算结果',
    settle_ledger_id    BIGINT          DEFAULT NULL COMMENT '结算账变流水ID',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '结算状态：1成功 2失败',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_baccarat_settlement_no (settlement_no),
    UNIQUE KEY uk_baccarat_settlement_order (order_id),
    KEY idx_baccarat_settlement_round (round_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='百家乐结算记录';

-- ==================== 运营统计 ====================
CREATE TABLE IF NOT EXISTS baccarat_statistics (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    stat_date           DATE            NOT NULL COMMENT '统计日期',
    table_id            BIGINT          DEFAULT NULL COMMENT '牌桌ID，NULL表示全平台汇总',
    table_type          VARCHAR(32)     DEFAULT NULL COMMENT '桌台类型',
    bet_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '投注总额',
    payout_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '派彩总额',
    ggr                 DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '毛博彩收入GGR',
    bettor_count        INT             NOT NULL DEFAULT 0 COMMENT '投注人数',
    bet_order_count     INT             NOT NULL DEFAULT 0 COMMENT '注单数量',
    round_count         INT             NOT NULL DEFAULT 0 COMMENT '开局数量',
    online_peak         INT             NOT NULL DEFAULT 0 COMMENT '在线峰值人数',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_baccarat_stat (tenant_id, stat_date, table_id),
    KEY idx_baccarat_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='百家乐日报';

-- ==================== 种子数据 ====================
INSERT INTO baccarat_table (id, tenant_id, table_code, table_name, table_type, hall_code,
    min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status, sort_order)
VALUES
    (70001, 1, 'BAC-CLASSIC-01', '经典百家乐A厅', 'CLASSIC', 'MAIN',
     10.0000, 5000.0000,
     '{"BANKER":{"min":10,"max":5000},"PLAYER":{"min":10,"max":5000},"TIE":{"min":10,"max":500},"BANKER_PAIR":{"min":10,"max":200},"PLAYER_PAIR":{"min":10,"max":200},"ANY_PAIR":{"min":10,"max":200},"PERFECT_PAIR":{"min":10,"max":100},"LUCKY_6":{"min":10,"max":200},"SUPER_6":{"min":10,"max":200},"PANDA_8":{"min":10,"max":100},"DRAGON_BONUS":{"min":10,"max":200}}',
     '荷官小美', 'BR70001001', 12, 1, 1),
    (70002, 1, 'BAC-SPEED-01', '极速百家乐', 'SPEED', 'SPEED',
     10.0000, 3000.0000,
     '{"BANKER":{"min":10,"max":3000},"PLAYER":{"min":10,"max":3000},"TIE":{"min":10,"max":300},"BANKER_PAIR":{"min":10,"max":100},"PLAYER_PAIR":{"min":10,"max":100}}',
     '荷官安娜', 'BR70002001', 28, 1, 2),
    (70003, 1, 'BAC-CLASSIC-02', '经典百家乐B厅', 'CLASSIC', 'MAIN',
     50.0000, 20000.0000,
     '{"BANKER":{"min":50,"max":20000},"PLAYER":{"min":50,"max":20000},"TIE":{"min":50,"max":2000},"BANKER_PAIR":{"min":50,"max":1000},"PLAYER_PAIR":{"min":50,"max":1000}}',
     '荷官Linda', 'BR70003001', 5, 1, 3),
    (70004, 1, 'BAC-FLAGSHIP-01', '旗舰厅百家乐', 'FLAGSHIP', 'VIP',
     100.0000, 50000.0000,
     '{"BANKER":{"min":100,"max":50000},"PLAYER":{"min":100,"max":50000},"TIE":{"min":100,"max":5000},"BANKER_PAIR":{"min":100,"max":2000},"PLAYER_PAIR":{"min":100,"max":2000}}',
     '荷官Royal', NULL, 0, 0, 4)
ON DUPLICATE KEY UPDATE
    table_name = VALUES(table_name),
    status = VALUES(status),
    bet_limit_json = VALUES(bet_limit_json);

-- 同步到 casino_table 供现有前端列表兼容
INSERT INTO casino_provider (id, provider_code, provider_name, api_endpoint, api_key, callback_secret, status)
VALUES (60001, 'SPORTBET_LIVE', 'SportBet Live', 'internal', 'internal-key', 'sportbet-baccarat-secret', 1)
ON DUPLICATE KEY UPDATE provider_name = VALUES(provider_name);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type,
    min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status)
SELECT 70001, 60001, table_code, table_name, 'BACCARAT', min_bet, max_bet, bet_limit_json,
       dealer_name, current_round_no, online_players, status
FROM baccarat_table WHERE id = 70001
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name), status = VALUES(status);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type,
    min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status)
SELECT 70002, 60001, table_code, table_name, 'BACCARAT', min_bet, max_bet, bet_limit_json,
       dealer_name, current_round_no, online_players, status
FROM baccarat_table WHERE id = 70002
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name), status = VALUES(status);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type,
    min_bet, max_bet, bet_limit_json, dealer_name, current_round_no, online_players, status)
SELECT 70003, 60001, table_code, table_name, 'BACCARAT', min_bet, max_bet, bet_limit_json,
       dealer_name, current_round_no, online_players, status
FROM baccarat_table WHERE id = 70003
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name), status = VALUES(status);
