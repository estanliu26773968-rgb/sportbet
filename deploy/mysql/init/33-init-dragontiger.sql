-- SportBet Dragon Tiger Module DDL + Seed
USE sportbet;

CREATE TABLE IF NOT EXISTS dragontiger_table (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    table_code          VARCHAR(32)     NOT NULL COMMENT '桌台编码',
    table_name          VARCHAR(64)     NOT NULL COMMENT '桌台名称',
    min_bet             DECIMAL(18,4)   NOT NULL DEFAULT 10.0000 COMMENT '单注最低限额',
    max_bet             DECIMAL(18,4)   NOT NULL DEFAULT 5000.0000 COMMENT '单注最高限额',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '桌台状态：0维护 1开放 2关闭',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_dt_table_code (tenant_id, table_code),
    KEY idx_dt_table_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='龙虎牌桌';

CREATE TABLE IF NOT EXISTS dragontiger_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号，前缀DT',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    total_bet           DECIMAL(18,4)   NOT NULL COMMENT '总投注额',
    total_payout        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '总派彩额',
    winner              VARCHAR(16)     NULL COMMENT '赢家：DRAGON/TIGER/TIE',
    dragon_card         VARCHAR(8)      NULL COMMENT '龙方牌面',
    tiger_card          VARCHAR(8)      NULL COMMENT '虎方牌面',
    dragon_rank         TINYINT         NULL COMMENT '龙方牌点',
    tiger_rank          TINYINT         NULL COMMENT '虎方牌点',
    status              VARCHAR(16)     NOT NULL COMMENT '注单状态：SETTLED/CANCELLED',
    settle_status       VARCHAR(16)     NULL COMMENT '结算结果：WIN/LOSE',
    freeze_ledger_id    BIGINT          NULL COMMENT '冻结账变流水ID',
    settle_ledger_id    BIGINT          NULL COMMENT '结算账变流水ID',
    idempotent_key      VARCHAR(128)    NULL COMMENT '幂等键',
    client_ip           VARCHAR(64)     NULL COMMENT '客户端IP',
    debug_seed          BIGINT          NULL COMMENT '调试随机数种子',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    settled_at          DATETIME        NULL COMMENT '结算时间',
    UNIQUE KEY uk_dt_order_no (order_no),
    UNIQUE KEY uk_dt_idem (user_id, idempotent_key),
    KEY idx_dt_user_created (user_id, created_at),
    KEY idx_dt_table_created (table_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='龙虎注单';

CREATE TABLE IF NOT EXISTS dragontiger_bet_item (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '注单ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    bet_type            VARCHAR(32)     NOT NULL COMMENT '投注类型：DRAGON/TIGER/TIE等',
    bet_amount          DECIMAL(18,4)   NOT NULL COMMENT '投注金额',
    multiplier          DECIMAL(10,4)   NOT NULL DEFAULT 0 COMMENT '赔付倍数',
    payout_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '派彩金额',
    hit                 TINYINT         NOT NULL DEFAULT 0 COMMENT '是否命中：0否 1是',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_dt_bet_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='龙虎投注明细';

CREATE TABLE IF NOT EXISTS dragontiger_result (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '注单ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    winner              VARCHAR(16)     NOT NULL COMMENT '赢家：DRAGON/TIGER/TIE',
    dragon_card         VARCHAR(8)      NOT NULL COMMENT '龙方牌面',
    tiger_card          VARCHAR(8)      NOT NULL COMMENT '虎方牌面',
    dragon_rank         TINYINT         NOT NULL COMMENT '龙方牌点',
    tiger_rank          TINYINT         NOT NULL COMMENT '虎方牌点',
    dragon_red          TINYINT         NOT NULL DEFAULT 0 COMMENT '龙方是否红牌：0否 1是',
    tiger_red           TINYINT         NOT NULL DEFAULT 0 COMMENT '虎方是否红牌：0否 1是',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_dt_result_order (order_id),
    KEY idx_dt_result_table (table_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='龙虎开牌快照';

INSERT INTO dragontiger_table (id, tenant_id, table_code, table_name, min_bet, max_bet, status, sort_order)
VALUES (73001, 1, 'DT-CLASSIC-01', 'Classic Dragon Tiger', 10.0000, 5000.0000, 1, 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, status)
VALUES (73001, 60001, 'DT-CLASSIC-01', 'Classic Dragon Tiger', 'DRAGON_TIGER', 10.0000, 5000.0000, '{"min":10,"max":5000}', 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name);
