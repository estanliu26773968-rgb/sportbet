USE sportbet;

CREATE TABLE IF NOT EXISTS agent_info (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '关联用户ID',
    agent_code          VARCHAR(16)     NOT NULL COMMENT '代理邀请码',
    agent_level         VARCHAR(16)     NOT NULL COMMENT '代理等级标识：MASTER/AGENT_LEVEL_1等',
    level               TINYINT         NOT NULL COMMENT '代理层级数值',
    parent_agent_id     BIGINT          DEFAULT NULL COMMENT '上级代理ID',
    agent_path          VARCHAR(512)    NOT NULL COMMENT '代理层级路径',
    commission_rate     DECIMAL(8,4)    NOT NULL DEFAULT 0.0000 COMMENT '佣金比例',
    team_count          INT             NOT NULL DEFAULT 0 COMMENT '直属及下级团队人数',
    total_bet_amount    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计团队投注额',
    total_commission    DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计佣金收入',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0禁用/1启用',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_agent_user (user_id),
    UNIQUE KEY uk_agent_code (agent_code),
    KEY idx_parent_agent (parent_agent_id),
    KEY idx_agent_path (agent_path(128))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理账户信息';

CREATE TABLE IF NOT EXISTS agent_relation (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    agent_id            BIGINT          NOT NULL COMMENT '所属代理ID',
    parent_agent_id     BIGINT          DEFAULT NULL COMMENT '上级代理ID',
    agent_path          VARCHAR(512)    NOT NULL COMMENT '代理层级路径',
    level               TINYINT         NOT NULL COMMENT '绑定层级',
    bind_source         VARCHAR(16)     NOT NULL DEFAULT 'INVITE' COMMENT '绑定来源：INVITE/REGISTER等',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0解绑/1有效',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_relation_user (user_id),
    KEY idx_relation_agent (agent_id),
    KEY idx_relation_parent (parent_agent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户与代理绑定关系';

CREATE TABLE IF NOT EXISTS agent_report (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    agent_id                BIGINT          NOT NULL COMMENT '代理ID',
    report_date             DATE            NOT NULL COMMENT '统计日期',
    bet_user_count          INT             NOT NULL DEFAULT 0 COMMENT '当日投注用户数',
    bet_amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '当日投注额',
    win_loss_amount         DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '当日输赢额',
    commission_amount       DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '当日佣金',
    total_bet_user_count    INT             NOT NULL DEFAULT 0 COMMENT '累计投注用户数',
    total_bet_amount        DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计投注额',
    total_win_loss_amount   DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计输赢额',
    total_commission_amount DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '累计佣金',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_agent_date (agent_id, report_date),
    KEY idx_report_date (report_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理业绩日报';

INSERT INTO agent_info (id, user_id, agent_code, agent_level, level, parent_agent_id, agent_path,
                        commission_rate, status)
VALUES (1, 0, 'MASTER', 'MASTER', 0, NULL, '/1/', 0.0000, 1)
ON DUPLICATE KEY UPDATE agent_code = VALUES(agent_code);

INSERT INTO agent_info (id, user_id, agent_code, agent_level, level, parent_agent_id, agent_path,
                        commission_rate, status)
VALUES (10001, 90001, 'A001', 'AGENT_LEVEL_1', 1, 1, '/1/10001/', 0.0500, 1)
ON DUPLICATE KEY UPDATE agent_code = VALUES(agent_code);

INSERT INTO agent_info (id, user_id, agent_code, agent_level, level, parent_agent_id, agent_path,
                        commission_rate, status)
VALUES (10002, 90002, 'B001', 'AGENT_LEVEL_2', 2, 10001, '/1/10001/10002/', 0.0200, 1)
ON DUPLICATE KEY UPDATE agent_code = VALUES(agent_code);
