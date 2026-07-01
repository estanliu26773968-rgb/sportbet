USE sportbet;

CREATE TABLE IF NOT EXISTS system_config (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    config_key      VARCHAR(64)     NOT NULL COMMENT '配置项键名',
    config_value    JSON            NOT NULL COMMENT '配置项值JSON',
    description     VARCHAR(256)    DEFAULT NULL COMMENT '配置项说明',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统全局配置表';
