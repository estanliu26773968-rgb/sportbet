USE sportbet;

-- ==================== 彩票模块扩展表 ====================

CREATE TABLE IF NOT EXISTS lottery_issue (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    issue_no        VARCHAR(16)     NOT NULL COMMENT '期号',
    lottery_type    VARCHAR(32)     NOT NULL DEFAULT 'SSQ' COMMENT '彩种类型：SSQ/DLT等',
    sale_start      DATETIME        NOT NULL COMMENT '销售开始时间',
    sale_end        DATETIME        NOT NULL COMMENT '销售截止时间',
    draw_time       DATETIME        DEFAULT NULL COMMENT '开奖时间',
    draw_numbers    VARCHAR(256)    DEFAULT NULL COMMENT '开奖号码',
    status          TINYINT         NOT NULL DEFAULT 0 COMMENT '状态：0销售中/1已截止/2已开奖/3已结算',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_type_issue (lottery_type, issue_no),
    KEY idx_status_sale_end (status, sale_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='彩票销售期次';

CREATE TABLE IF NOT EXISTS lottery_chase (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    chase_no            VARCHAR(32)     NOT NULL COMMENT '追号编号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    lottery_type        VARCHAR(32)     NOT NULL DEFAULT 'SSQ' COMMENT '彩种类型',
    bet_numbers         VARCHAR(256)    NOT NULL COMMENT '追号投注号码',
    bet_count           INT             NOT NULL DEFAULT 1 COMMENT '每注注数',
    multiple            INT             NOT NULL DEFAULT 1 COMMENT '每注倍数',
    amount_per_period   DECIMAL(18,4)   NOT NULL COMMENT '每期投注金额',
    total_periods       INT             NOT NULL COMMENT '总追号期数',
    remaining_periods   INT             NOT NULL COMMENT '剩余期数',
    stop_on_win         TINYINT         NOT NULL DEFAULT 1 COMMENT '中奖即停：0否/1是',
    status              TINYINT         NOT NULL DEFAULT 0 COMMENT '状态：0进行中/1已完成/2已取消',
    start_issue_no      VARCHAR(16)     NOT NULL COMMENT '起始期号',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_chase_no (chase_no),
    KEY idx_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='彩票追号计划';

CREATE TABLE IF NOT EXISTS lottery_settlement (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    settlement_no       VARCHAR(32)     NOT NULL COMMENT '结算单号',
    order_no            VARCHAR(32)     NOT NULL COMMENT '关联投注单号',
    issue_no            VARCHAR(16)     NOT NULL COMMENT '开奖期号',
    lottery_type        VARCHAR(32)     NOT NULL COMMENT '彩种类型',
    prize_level         INT             DEFAULT NULL COMMENT '中奖等级',
    prize_amount        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '中奖金额',
    net_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '净派彩金额',
    callback_id         VARCHAR(64)     NOT NULL COMMENT '回调幂等ID',
    status              TINYINT         NOT NULL COMMENT '状态：0待处理/1已结算/2失败',
    settle_ledger_id    BIGINT          DEFAULT NULL COMMENT '结算账变流水ID',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_settlement_no (settlement_no),
    UNIQUE KEY uk_callback_order (callback_id, order_no),
    KEY idx_order_no (order_no),
    KEY idx_issue_no (issue_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='彩票结算记录';

-- 种子：当前销售期
INSERT INTO lottery_issue (id, issue_no, lottery_type, sale_start, sale_end, draw_time, status)
VALUES (80001, '2026001', 'SSQ', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), NULL, 0)
ON DUPLICATE KEY UPDATE sale_end = DATE_ADD(NOW(), INTERVAL 2 DAY), status = 0;

INSERT INTO lottery_issue (id, issue_no, lottery_type, sale_start, sale_end, draw_time, status)
VALUES (80002, '2026002', 'SSQ', DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 5 DAY), NULL, 0)
ON DUPLICATE KEY UPDATE sale_end = DATE_ADD(NOW(), INTERVAL 5 DAY);
