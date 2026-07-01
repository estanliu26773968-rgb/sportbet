-- SportBet Roulette Module DDL + Seed (European 0-36)
USE sportbet;

CREATE TABLE IF NOT EXISTS roulette_table (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    table_code          VARCHAR(32)     NOT NULL COMMENT '桌台编码',
    table_name          VARCHAR(64)     NOT NULL COMMENT '桌台名称',
    variant             VARCHAR(16)     NOT NULL DEFAULT 'EUROPEAN' COMMENT '轮盘变体：EUROPEAN等',
    min_bet             DECIMAL(18,4)   NOT NULL DEFAULT 1.0000 COMMENT '单注最低限额',
    max_bet             DECIMAL(18,4)   NOT NULL DEFAULT 10000.0000 COMMENT '单注最高限额',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '桌台状态：0维护 1开放 2关闭',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_roulette_table_code (tenant_id, table_code),
    KEY idx_roulette_table_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮盘牌桌';

CREATE TABLE IF NOT EXISTS roulette_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tenant_id           BIGINT          NOT NULL DEFAULT 1 COMMENT '租户ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号，前缀RL',
    user_id             BIGINT          NOT NULL COMMENT '会员ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    total_bet           DECIMAL(18,4)   NOT NULL COMMENT '总投注额',
    total_payout        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '总派彩额',
    spin_result         INT             NULL COMMENT '开奖号码：0-36',
    result_color        VARCHAR(16)     NULL COMMENT '开奖颜色：RED/BLACK/GREEN',
    result_parity       VARCHAR(16)     NULL COMMENT '开奖单双：ODD/EVEN/NONE',
    result_dozen        VARCHAR(16)     NULL COMMENT '开奖打位：DOZEN_1/DOZEN_2/DOZEN_3/NONE',
    status              VARCHAR(16)     NOT NULL COMMENT '注单状态：PENDING/SETTLED/CANCELLED',
    settle_status       VARCHAR(16)     NULL COMMENT '结算结果：WIN/LOSE',
    freeze_ledger_id    BIGINT          NULL COMMENT '冻结账变流水ID',
    settle_ledger_id    BIGINT          NULL COMMENT '结算账变流水ID',
    idempotent_key      VARCHAR(128)    NULL COMMENT '幂等键',
    client_ip           VARCHAR(64)     NULL COMMENT '客户端IP',
    debug_seed          BIGINT          NULL COMMENT '调试随机数种子',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    settled_at          DATETIME        NULL COMMENT '结算时间',
    UNIQUE KEY uk_roulette_order_no (order_no),
    UNIQUE KEY uk_roulette_idem (user_id, idempotent_key),
    KEY idx_roulette_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮盘注单';

CREATE TABLE IF NOT EXISTS roulette_bet_item (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '注单ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    bet_type            VARCHAR(16)     NOT NULL COMMENT '投注类型：RED/BLACK/ODD/EVEN/STRAIGHT/DOZEN_1/DOZEN_2/DOZEN_3',
    bet_number          INT             NULL COMMENT '直注号码：0-36',
    bet_amount          DECIMAL(18,4)   NOT NULL COMMENT '投注金额',
    multiplier          DECIMAL(10,4)   NOT NULL DEFAULT 0 COMMENT '赔付倍数',
    payout_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '派彩金额',
    hit                 TINYINT         NOT NULL DEFAULT 0 COMMENT '是否命中：0否 1是',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_roulette_bet_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮盘投注明细';

CREATE TABLE IF NOT EXISTS roulette_spin_result (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '注单ID',
    order_no            VARCHAR(64)     NOT NULL COMMENT '注单号',
    spin_number         INT             NOT NULL COMMENT '开奖号码',
    color               VARCHAR(16)     NOT NULL COMMENT '开奖颜色',
    parity              VARCHAR(16)     NOT NULL COMMENT '开奖单双',
    dozen               VARCHAR(16)     NOT NULL COMMENT '开奖打位',
    hit_items_json      JSON            NULL COMMENT '命中投注项明细JSON',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_roulette_spin_order (order_id),
    KEY idx_roulette_spin_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮盘开奖快照';

INSERT INTO roulette_table (id, tenant_id, table_code, table_name, variant, min_bet, max_bet, status, sort_order)
VALUES (72001, 1, 'RL-EUROPEAN-01', 'European Roulette', 'EUROPEAN', 1.0000, 10000.0000, 1, 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name);

INSERT INTO casino_table (id, provider_id, table_code, table_name, game_type, min_bet, max_bet, bet_limit_json, status)
VALUES (72001, 60001, 'RL-EUROPEAN-01', 'European Roulette', 'ROULETTE', 1.0000, 10000.0000, '{"min":1,"max":10000}', 1)
ON DUPLICATE KEY UPDATE table_name = VALUES(table_name);
