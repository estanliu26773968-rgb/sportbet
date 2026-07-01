-- SportBet Native Reel Slot (SL* orders)
USE sportbet;

CREATE TABLE IF NOT EXISTS slot_order (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id       BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no        VARCHAR(64)     NOT NULL COMMENT '注单号，前缀SL',
    user_id         BIGINT          NOT NULL COMMENT '会员ID',
    game_code       VARCHAR(64)     NOT NULL DEFAULT 'CLASSIC_3X3' COMMENT '游戏编码',
    bet_amount      DECIMAL(18,4)   NOT NULL COMMENT '投注金额',
    reel_count      INT             NOT NULL DEFAULT 3 COMMENT '转轴数量',
    payline_count   INT             NOT NULL DEFAULT 5 COMMENT '有效赔付线数',
    total_multiplier DECIMAL(10,4)  NOT NULL DEFAULT 0 COMMENT '总赔付倍数',
    win_amount      DECIMAL(18,4)   NOT NULL DEFAULT 0 COMMENT '中奖派彩额',
    status          VARCHAR(16)     NOT NULL COMMENT '注单状态',
    settle_status   VARCHAR(16)     NULL COMMENT '结算结果',
    freeze_ledger_id BIGINT         NULL COMMENT '冻结账变流水ID',
    settle_ledger_id BIGINT         NULL COMMENT '结算账变流水ID',
    idempotent_key  VARCHAR(128)    NULL COMMENT '幂等键',
    client_ip       VARCHAR(64)     NULL COMMENT '客户端IP',
    debug_seed      BIGINT          NULL COMMENT '调试随机数种子',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    settled_at      DATETIME        NULL COMMENT '结算时间',
    UNIQUE KEY uk_slot_order_no (order_no),
    UNIQUE KEY uk_slot_idem (user_id, idempotent_key),
    KEY idx_slot_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原生转轴老虎机注单';

CREATE TABLE IF NOT EXISTS slot_result (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_id        BIGINT          NOT NULL COMMENT '注单ID',
    order_no        VARCHAR(64)     NOT NULL COMMENT '注单号',
    reel_grid_json  JSON            NOT NULL COMMENT '转轴符号矩阵JSON',
    hit_paylines_json JSON          NULL COMMENT '命中赔付线明细JSON',
    scatter_count   INT             NOT NULL DEFAULT 0 COMMENT 'Scatter符号数量',
    wild_count      INT             NOT NULL DEFAULT 0 COMMENT 'Wild符号数量',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_slot_result_order (order_id),
    KEY idx_slot_result_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原生转轴老虎机开奖结果';

CREATE TABLE IF NOT EXISTS slot_symbol_config (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    game_code       VARCHAR(64)     NOT NULL COMMENT '游戏编码',
    symbol_code     VARCHAR(32)     NOT NULL COMMENT '符号编码',
    symbol_type     VARCHAR(16)     NOT NULL COMMENT '符号类型：NORMAL/WILD/SCATTER',
    weight          INT             NOT NULL DEFAULT 1 COMMENT '转轴权重',
    payout_x3       DECIMAL(10,4)   NOT NULL DEFAULT 0 COMMENT '三连赔付倍数',
    payout_x4       DECIMAL(10,4)   NOT NULL DEFAULT 0 COMMENT '四连赔付倍数',
    payout_x5       DECIMAL(10,4)   NOT NULL DEFAULT 0 COMMENT '五连赔付倍数',
    enabled         TINYINT         NOT NULL DEFAULT 1 COMMENT '是否启用：0否 1是',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_symbol_game (game_code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='老虎机符号权重与赔付配置';

CREATE TABLE IF NOT EXISTS slot_payline_config (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    game_code       VARCHAR(64)     NOT NULL COMMENT '游戏编码',
    line_index      INT             NOT NULL COMMENT '赔付线索引',
    positions_json  JSON            NOT NULL COMMENT '各转轴行位置JSON',
    enabled         TINYINT         NOT NULL DEFAULT 1 COMMENT '是否启用：0否 1是',
    UNIQUE KEY uk_payline_game_line (game_code, line_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='老虎机赔付线配置';

CREATE TABLE IF NOT EXISTS slot_payout_log (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_no        VARCHAR(64)     NOT NULL COMMENT '注单号',
    payline_index   INT             NULL COMMENT '命中赔付线索引',
    symbol_code     VARCHAR(32)     NOT NULL COMMENT '中奖符号编码',
    match_count     INT             NOT NULL COMMENT '连续匹配数量',
    multiplier      DECIMAL(10,4)   NOT NULL COMMENT '赔付倍数',
    payout_amount   DECIMAL(18,4)   NOT NULL COMMENT '派彩金额',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_payout_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='老虎机派彩明细日志';

-- CLASSIC_3X3 default config
INSERT INTO slot_symbol_config (id, game_code, symbol_code, symbol_type, weight, payout_x3, payout_x4, payout_x5, enabled)
VALUES
    (88001, 'CLASSIC_3X3', 'CHERRY',  'NORMAL',  30, 2.0,  5.0,  10.0, 1),
    (88002, 'CLASSIC_3X3', 'LEMON',   'NORMAL',  25, 3.0,  6.0,  12.0, 1),
    (88003, 'CLASSIC_3X3', 'ORANGE',  'NORMAL',  20, 4.0,  8.0,  16.0, 1),
    (88004, 'CLASSIC_3X3', 'PLUM',    'NORMAL',  15, 5.0, 10.0,  20.0, 1),
    (88005, 'CLASSIC_3X3', 'BELL',    'NORMAL',  10, 8.0, 16.0,  32.0, 1),
    (88006, 'CLASSIC_3X3', 'BAR',     'NORMAL',   8, 10.0, 20.0,  40.0, 1),
    (88007, 'CLASSIC_3X3', 'SEVEN',   'NORMAL',   5, 20.0, 50.0, 100.0, 1),
    (88008, 'CLASSIC_3X3', 'WILD',    'WILD',     4,  0.0,  0.0,   0.0, 1),
    (88009, 'CLASSIC_3X3', 'SCATTER', 'SCATTER',  3,  0.0,  0.0,   0.0, 1)
ON DUPLICATE KEY UPDATE weight = VALUES(weight);

INSERT INTO slot_payline_config (id, game_code, line_index, positions_json, enabled)
VALUES
    (88101, 'CLASSIC_3X3', 1, '[1,1,1]', 1),
    (88102, 'CLASSIC_3X3', 2, '[0,0,0]', 1),
    (88103, 'CLASSIC_3X3', 3, '[2,2,2]', 1),
    (88104, 'CLASSIC_3X3', 4, '[0,1,2]', 1),
    (88105, 'CLASSIC_3X3', 5, '[2,1,0]', 1)
ON DUPLICATE KEY UPDATE positions_json = VALUES(positions_json);
