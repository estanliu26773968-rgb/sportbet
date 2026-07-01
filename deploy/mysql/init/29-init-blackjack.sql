-- SportBet Blackjack Module DDL + Seed
USE sportbet;

CREATE TABLE IF NOT EXISTS blackjack_table (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    table_code          VARCHAR(32)     NOT NULL COMMENT '桌台编码',
    table_name          VARCHAR(64)     NOT NULL COMMENT '桌台名称',
    min_bet             DECIMAL(18,4)   NOT NULL DEFAULT 10.0000 COMMENT '单注最低限额',
    max_bet             DECIMAL(18,4)   NOT NULL DEFAULT 5000.0000 COMMENT '单注最高限额',
    deck_count          INT             NOT NULL DEFAULT 6 COMMENT '牌靴副数',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '桌台状态：0维护 1开放 2关闭',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_blackjack_table_code (tenant_id, table_code),
    KEY idx_blackjack_table_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='21点牌桌';

CREATE TABLE IF NOT EXISTS blackjack_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号，前缀BJ',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    bet_amount          DECIMAL(18,4)   NOT NULL COMMENT '初始投注额',
    effective_bet       DECIMAL(18,4)   NOT NULL COMMENT '有效投注额（含加倍后）',
    win_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '中奖派彩额',
    total_multiplier    DECIMAL(10,4)   NOT NULL DEFAULT 0 COMMENT '总赔付倍数',
    status              VARCHAR(16)     NOT NULL COMMENT '注单状态：PENDING/PLAYING/SETTLING/SETTLED/CANCELLED',
    settle_status       VARCHAR(16)     NULL COMMENT '结算结果：WIN/LOSE/PUSH',
    player_outcome      VARCHAR(16)     NULL COMMENT '玩家结果：WIN/LOSE/PUSH/BLACKJACK',
    freeze_ledger_id    BIGINT          NULL COMMENT '冻结账变流水ID',
    settle_ledger_id    BIGINT          NULL COMMENT '结算账变流水ID',
    idempotent_key      VARCHAR(128)    NULL COMMENT '幂等键',
    client_ip           VARCHAR(64)     NULL COMMENT '客户端IP',
    debug_seed          BIGINT          NULL COMMENT '调试随机数种子',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    settled_at          DATETIME        NULL COMMENT '结算时间',
    UNIQUE KEY uk_blackjack_order_no (order_no),
    UNIQUE KEY uk_blackjack_idem (user_id, idempotent_key),
    KEY idx_blackjack_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='21点注单';

CREATE TABLE IF NOT EXISTS blackjack_hand (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '注单ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    hand_index          INT             NOT NULL DEFAULT 0 COMMENT '手牌序号（分牌时递增）',
    role                VARCHAR(16)     NOT NULL COMMENT '角色：PLAYER/DEALER',
    cards_json          JSON            NOT NULL COMMENT '手牌明细JSON',
    hand_value          INT             NOT NULL DEFAULT 0 COMMENT '手牌点数',
    is_blackjack        TINYINT         NOT NULL DEFAULT 0 COMMENT '是否黑杰克：0否 1是',
    is_bust             TINYINT         NOT NULL DEFAULT 0 COMMENT '是否爆牌：0否 1是',
    is_stood            TINYINT         NOT NULL DEFAULT 0 COMMENT '是否停牌：0否 1是',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_blackjack_hand_order (order_id),
    KEY idx_blackjack_hand_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='21点手牌快照';

CREATE TABLE IF NOT EXISTS blackjack_action_log (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '注单ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    hand_index          INT             NOT NULL DEFAULT 0 COMMENT '手牌序号',
    action              VARCHAR(16)     NOT NULL COMMENT '操作类型：HIT/STAND/DOUBLE/SPLIT',
    card_drawn          VARCHAR(8)      NULL COMMENT '补牌牌面',
    hand_value_after    INT             NULL COMMENT '操作后手牌点数',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_blackjack_action_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='21点操作审计日志';

INSERT INTO blackjack_table (id, tenant_id, table_code, table_name, min_bet, max_bet, deck_count, status, sort_order)
VALUES (71001, 1, 'BJ-CLASSIC-01', 'Classic Blackjack', 10.0000, 5000.0000, 6, 1, 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, status)
VALUES (71001, 60001, 'BJ-CLASSIC-01', 'Classic Blackjack', 'BLACKJACK', 10.0000, 5000.0000, '{"min":10,"max":5000}', 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name);
