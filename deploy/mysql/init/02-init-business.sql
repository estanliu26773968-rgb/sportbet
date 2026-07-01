USE sportbet;

-- ==================== USDT/Crypto 模块 ====================
CREATE TABLE IF NOT EXISTS usdt_address (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id         BIGINT          NOT NULL COMMENT '用户ID',
    chain_type      VARCHAR(16)     NOT NULL COMMENT '链类型：TRC20/ERC20等',
    address         VARCHAR(128)    NOT NULL COMMENT '链上钱包地址',
    derivation_path VARCHAR(64)     DEFAULT NULL COMMENT 'HD钱包派生路径',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0禁用/1启用',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_address (address),
    UNIQUE KEY uk_user_chain (user_id, chain_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户USDT链上充值地址';

CREATE TABLE IF NOT EXISTS usdt_recharge (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    recharge_no             VARCHAR(32)     NOT NULL COMMENT '充值单号',
    user_id                 BIGINT          NOT NULL COMMENT '用户ID',
    address_id              BIGINT          DEFAULT NULL COMMENT '充值地址ID',
    chain_type              VARCHAR(16)     NOT NULL COMMENT '链类型',
    tx_hash                 VARCHAR(128)    NOT NULL COMMENT '链上交易哈希',
    from_address            VARCHAR(128)    DEFAULT NULL COMMENT '转出地址',
    to_address              VARCHAR(128)    NOT NULL COMMENT '平台收款地址',
    amount                  DECIMAL(18,4)   NOT NULL COMMENT '充值金额',
    confirmations           INT             NOT NULL DEFAULT 0 COMMENT '当前确认数',
    required_confirmations  INT             NOT NULL COMMENT '入账所需确认数',
    status                  TINYINT         NOT NULL COMMENT '状态：0待确认/1确认中/2已入账/3异常',
    ledger_id               BIGINT          DEFAULT NULL COMMENT '入账账变流水ID',
    confirmed_at            DATETIME        DEFAULT NULL COMMENT '确认入账时间',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_recharge_no (recharge_no),
    UNIQUE KEY uk_tx_hash (tx_hash),
    KEY idx_user_id_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='USDT链上充值订单';

CREATE TABLE IF NOT EXISTS usdt_withdraw (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    withdraw_no         VARCHAR(32)     NOT NULL COMMENT '提现单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    chain_type          VARCHAR(16)     NOT NULL COMMENT '链类型',
    to_address          VARCHAR(128)    NOT NULL COMMENT '用户收款地址',
    amount              DECIMAL(18,4)   NOT NULL COMMENT '申请提现金额',
    fee                 DECIMAL(18,4)   NOT NULL COMMENT '链上手续费',
    actual_amount       DECIMAL(18,4)   NOT NULL COMMENT '实际打款金额',
    tx_hash             VARCHAR(128)    DEFAULT NULL COMMENT '链上交易哈希',
    status              TINYINT         NOT NULL COMMENT '状态：0待审核/1审核通过/2打款中/3成功/4拒绝/5失败',
    audit_user_id       BIGINT          DEFAULT NULL COMMENT '审核人ID',
    freeze_ledger_id    BIGINT          DEFAULT NULL COMMENT '冻结账变流水ID',
    debit_ledger_id     BIGINT          DEFAULT NULL COMMENT '扣款账变流水ID',
    fail_reason         VARCHAR(256)    DEFAULT NULL COMMENT '失败原因',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_withdraw_no (withdraw_no),
    KEY idx_tx_hash (tx_hash),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='USDT链上提现订单';

CREATE TABLE IF NOT EXISTS blockchain_tx (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    tx_hash         VARCHAR(128)    NOT NULL COMMENT '链上交易哈希',
    chain_type      VARCHAR(16)     NOT NULL COMMENT '链类型',
    tx_type         VARCHAR(16)     NOT NULL COMMENT '交易类型：RECHARGE/WITHDRAW等',
    biz_no          VARCHAR(32)     NOT NULL COMMENT '关联业务单号',
    from_address    VARCHAR(128)    DEFAULT NULL COMMENT '转出地址',
    to_address      VARCHAR(128)    NOT NULL COMMENT '转入地址',
    amount          DECIMAL(18,4)   NOT NULL COMMENT '交易金额',
    confirmations   INT             DEFAULT 0 COMMENT '确认数',
    block_number    BIGINT          DEFAULT NULL COMMENT '区块高度',
    block_time      DATETIME        DEFAULT NULL COMMENT '区块时间',
    gas_fee         DECIMAL(18,8)   DEFAULT NULL COMMENT 'Gas手续费',
    status          TINYINT         NOT NULL COMMENT '状态：0待确认/1已确认/2失败',
    raw_data        JSON            DEFAULT NULL COMMENT '链上原始数据JSON',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_tx_hash (tx_hash),
    KEY idx_biz_no (biz_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='区块链交易记录';

-- ==================== 体育竞猜模块 ====================
CREATE TABLE IF NOT EXISTS match_info (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    external_id     VARCHAR(64)     NOT NULL COMMENT '外部数据源赛事ID',
    sport_type      VARCHAR(16)     NOT NULL COMMENT '运动类型：FOOTBALL/BASKETBALL等',
    league_name     VARCHAR(128)    NOT NULL COMMENT '联赛名称',
    home_team       VARCHAR(128)    NOT NULL COMMENT '主队名称',
    away_team       VARCHAR(128)    NOT NULL COMMENT '客队名称',
    home_score      INT             DEFAULT 0 COMMENT '主队比分',
    away_score      INT             DEFAULT 0 COMMENT '客队比分',
    match_status    TINYINT         NOT NULL COMMENT '赛事状态：0未开始/1进行中/2已结束/3已取消',
    bet_status      TINYINT         NOT NULL COMMENT '受注状态：0关闭/1开放',
    start_time      DATETIME        NOT NULL COMMENT '开赛时间',
    end_time        DATETIME        DEFAULT NULL COMMENT '结束时间',
    result_source   VARCHAR(32)     DEFAULT NULL COMMENT '赛果来源',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_external_id (external_id),
    KEY idx_sport_status_time (sport_type, match_status, start_time),
    KEY idx_start_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体育赛事信息';

CREATE TABLE IF NOT EXISTS odds_info (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    match_id        BIGINT          NOT NULL COMMENT '赛事ID',
    external_id     VARCHAR(64)     DEFAULT NULL COMMENT '外部盘口ID',
    market_type     VARCHAR(32)     NOT NULL COMMENT '玩法市场：让球/大小/独赢等',
    bet_type        VARCHAR(16)     NOT NULL COMMENT '投注类型',
    selection       VARCHAR(32)     NOT NULL COMMENT '投注选项',
    handicap        DECIMAL(8,2)    DEFAULT NULL COMMENT '让球/大小盘口值',
    odds            DECIMAL(8,4)    NOT NULL COMMENT '当前赔率',
    status          TINYINT         NOT NULL COMMENT '状态：0停售/1在售',
    version         INT             NOT NULL DEFAULT 0 COMMENT '赔率版本号',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_match_market (match_id, market_type, bet_type),
    KEY idx_external_id (external_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体育赛事盘口赔率';

CREATE TABLE IF NOT EXISTS bet_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '投注单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    bet_type            VARCHAR(16)     NOT NULL COMMENT '投注类型：SINGLE/PARLAY等',
    bet_count           INT             NOT NULL DEFAULT 1 COMMENT '串关场次数',
    total_stake         DECIMAL(18,4)   NOT NULL COMMENT '总投注额',
    total_odds          DECIMAL(12,4)   NOT NULL COMMENT '综合赔率',
    potential_win       DECIMAL(18,4)   NOT NULL COMMENT '可赢金额',
    actual_win          DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '实际派彩金额',
    status              TINYINT         NOT NULL COMMENT '状态：0待确认/1已冻结/2已结算/3已取消',
    settle_result       VARCHAR(16)     DEFAULT NULL COMMENT '结算结果：WIN/LOSE/PUSH等',
    freeze_ledger_id    BIGINT          DEFAULT NULL COMMENT '冻结账变流水ID',
    settle_ledger_id    BIGINT          DEFAULT NULL COMMENT '结算账变流水ID',
    client_ip           VARCHAR(45)     DEFAULT NULL COMMENT '下注客户端IP',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算时间',
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id_status (user_id, status),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体育投注主单';

CREATE TABLE IF NOT EXISTS bet_detail (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    bet_order_id    BIGINT          NOT NULL COMMENT '投注主单ID',
    order_no        VARCHAR(32)     NOT NULL COMMENT '投注单号',
    match_id        BIGINT          NOT NULL COMMENT '赛事ID',
    odds_id         BIGINT          NOT NULL COMMENT '赔率ID',
    market_type     VARCHAR(32)     NOT NULL COMMENT '玩法市场',
    selection       VARCHAR(32)     NOT NULL COMMENT '投注选项',
    handicap        DECIMAL(8,2)    DEFAULT NULL COMMENT '盘口值',
    odds_value      DECIMAL(8,4)    NOT NULL COMMENT '下注时赔率',
    odds_version    INT             NOT NULL COMMENT '下注时赔率版本',
    stake           DECIMAL(18,4)   NOT NULL COMMENT '本项投注额',
    result          VARCHAR(16)     DEFAULT NULL COMMENT '赛果：WIN/LOSE/PUSH等',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_bet_order_id (bet_order_id),
    KEY idx_match_id (match_id),
    KEY idx_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体育投注明细';

-- ==================== 真人娱乐场模块 ====================
CREATE TABLE IF NOT EXISTS casino_provider (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    provider_code   VARCHAR(32)     NOT NULL COMMENT '供应商编码',
    provider_name   VARCHAR(64)     NOT NULL COMMENT '供应商名称',
    api_endpoint    VARCHAR(256)    NOT NULL COMMENT 'API接入地址',
    api_key         VARCHAR(256)    DEFAULT NULL COMMENT 'API密钥',
    callback_secret VARCHAR(256)    DEFAULT NULL COMMENT '回调验签密钥',
    callback_url    VARCHAR(256)    DEFAULT NULL COMMENT '回调通知地址',
    game_types      JSON            DEFAULT NULL COMMENT '支持游戏类型JSON',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0禁用/1启用',
    config_json     JSON            DEFAULT NULL COMMENT '扩展配置JSON',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_provider_code (provider_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='真人娱乐场游戏供应商';

CREATE TABLE IF NOT EXISTS casino_table (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    provider_id         BIGINT          NOT NULL COMMENT '供应商ID',
    table_code          VARCHAR(64)     NOT NULL COMMENT '牌桌编码',
    table_name          VARCHAR(128)    NOT NULL COMMENT '牌桌名称',
    game_type           VARCHAR(32)     NOT NULL COMMENT '游戏类型：BACCARAT/ROULETTE等',
    min_bet             DECIMAL(18,4)   NOT NULL COMMENT '最小投注额',
    max_bet             DECIMAL(18,4)   NOT NULL COMMENT '最大投注额',
    bet_limit_json      JSON            NOT NULL COMMENT '各玩法限红JSON',
    dealer_name         VARCHAR(64)     DEFAULT NULL COMMENT '荷官名称',
    current_round_no    VARCHAR(32)     DEFAULT NULL COMMENT '当前局号',
    online_players      INT             DEFAULT 0 COMMENT '在线玩家数',
    stream_url          VARCHAR(512)    DEFAULT NULL COMMENT '视频流地址',
    status              TINYINT         NOT NULL COMMENT '状态：0维护/1开放/2关闭',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_provider_table (provider_id, table_code),
    KEY idx_game_type_status (game_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='真人娱乐场牌桌';

CREATE TABLE IF NOT EXISTS casino_game_session (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    session_no          VARCHAR(32)     NOT NULL COMMENT '会话编号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    provider_id         BIGINT          NOT NULL COMMENT '供应商ID',
    status              TINYINT         NOT NULL COMMENT '状态：0进行中/1已结束/2已过期',
    enter_token         VARCHAR(256)    DEFAULT NULL COMMENT '进桌令牌',
    provider_session_id VARCHAR(64)     DEFAULT NULL COMMENT '供应商会话ID',
    client_ip           VARCHAR(45)     DEFAULT NULL COMMENT '客户端IP',
    device_info         VARCHAR(256)    DEFAULT NULL COMMENT '设备信息',
    started_at          DATETIME        DEFAULT NULL COMMENT '开始时间',
    ended_at            DATETIME        DEFAULT NULL COMMENT '结束时间',
    expired_at          DATETIME        NOT NULL COMMENT '过期时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_session_no (session_no),
    KEY idx_user_status (user_id, status),
    KEY idx_table_id (table_id),
    KEY idx_expired_at (expired_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='真人娱乐场游戏会话';

CREATE TABLE IF NOT EXISTS casino_bet_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '投注单号',
    session_id          BIGINT          NOT NULL COMMENT '游戏会话ID',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    table_id            BIGINT          NOT NULL COMMENT '牌桌ID',
    provider_id         BIGINT          NOT NULL COMMENT '供应商ID',
    round_no            VARCHAR(32)     NOT NULL COMMENT '局号',
    game_type           VARCHAR(32)     NOT NULL COMMENT '游戏类型',
    bet_areas           JSON            NOT NULL COMMENT '投注区域明细JSON',
    total_stake         DECIMAL(18,4)   NOT NULL COMMENT '总投注额',
    status              TINYINT         NOT NULL COMMENT '状态：0待确认/1已冻结/2已结算/3已取消',
    settle_result       VARCHAR(16)     DEFAULT NULL COMMENT '结算结果',
    win_amount          DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '派彩金额',
    freeze_ledger_id    BIGINT          DEFAULT NULL COMMENT '冻结账变流水ID',
    settle_ledger_id    BIGINT          DEFAULT NULL COMMENT '结算账变流水ID',
    client_ip           VARCHAR(45)     DEFAULT NULL COMMENT '客户端IP',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算时间',
    UNIQUE KEY uk_order_no (order_no),
    UNIQUE KEY uk_user_round_table (user_id, table_id, round_no),
    KEY idx_user_round (user_id, round_no),
    KEY idx_table_round (table_id, round_no),
    KEY idx_session_id (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='真人娱乐场投注订单';

CREATE TABLE IF NOT EXISTS casino_settlement (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    settlement_no       VARCHAR(32)     NOT NULL COMMENT '结算单号',
    order_no            VARCHAR(32)     NOT NULL COMMENT '关联投注单号',
    round_no            VARCHAR(32)     NOT NULL COMMENT '局号',
    provider_round_id   VARCHAR(64)     DEFAULT NULL COMMENT '供应商局ID',
    game_result         JSON            NOT NULL COMMENT '游戏结果JSON',
    win_amount          DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '赢额',
    loss_amount         DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '输额',
    net_amount          DECIMAL(18,4)   NOT NULL COMMENT '净输赢',
    result_type         VARCHAR(16)     NOT NULL COMMENT '结果类型：WIN/LOSE/PUSH等',
    callback_id         VARCHAR(64)     NOT NULL COMMENT '回调幂等ID',
    status              TINYINT         NOT NULL COMMENT '状态：0待处理/1已结算/2失败',
    settle_ledger_id    BIGINT          DEFAULT NULL COMMENT '结算账变流水ID',
    raw_callback        TEXT            DEFAULT NULL COMMENT '原始回调报文',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算时间',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_settlement_no (settlement_no),
    UNIQUE KEY uk_callback_id (callback_id),
    KEY idx_order_no (order_no),
    KEY idx_round_no (round_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='真人娱乐场结算记录';

-- ==================== 电子游戏模块 ====================
CREATE TABLE IF NOT EXISTS slot_provider (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    provider_code   VARCHAR(32)     NOT NULL COMMENT '供应商编码',
    provider_name   VARCHAR(64)     NOT NULL COMMENT '供应商名称',
    api_endpoint    VARCHAR(256)    NOT NULL COMMENT 'API接入地址',
    api_key         VARCHAR(256)    DEFAULT NULL COMMENT 'API密钥',
    callback_secret VARCHAR(256)    DEFAULT NULL COMMENT '回调验签密钥',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0禁用/1启用',
    config_json     JSON            DEFAULT NULL COMMENT '扩展配置JSON',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_provider_code (provider_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子游戏供应商';

CREATE TABLE IF NOT EXISTS slot_game (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    provider_id     BIGINT          NOT NULL COMMENT '供应商ID',
    game_code       VARCHAR(64)     NOT NULL COMMENT '游戏编码',
    game_name       VARCHAR(128)    NOT NULL COMMENT '游戏名称',
    game_type       VARCHAR(16)     NOT NULL COMMENT '游戏类型：SLOT/TABLE等',
    rtp             DECIMAL(6,4)    DEFAULT NULL COMMENT '理论返奖率RTP',
    min_bet         DECIMAL(18,4)   NOT NULL COMMENT '最小投注额',
    max_bet         DECIMAL(18,4)   NOT NULL COMMENT '最大投注额',
    has_jackpot     TINYINT         NOT NULL DEFAULT 0 COMMENT '是否含奖池：0否/1是',
    has_free_spin   TINYINT         NOT NULL DEFAULT 0 COMMENT '是否含免费旋转：0否/1是',
    jackpot_pool    DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '当前奖池金额',
    thumbnail_url   VARCHAR(256)    DEFAULT NULL COMMENT '游戏缩略图URL',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0下架/1上架',
    sort_order      INT             DEFAULT 0 COMMENT '排序权重',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_provider_game (provider_id, game_code),
    KEY idx_game_type_status (game_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子游戏目录';

CREATE TABLE IF NOT EXISTS slot_session (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    session_no              VARCHAR(32)     NOT NULL COMMENT '会话编号',
    user_id                 BIGINT          NOT NULL COMMENT '用户ID',
    game_id                 BIGINT          NOT NULL COMMENT '游戏ID',
    provider_id             BIGINT          NOT NULL COMMENT '供应商ID',
    status                  TINYINT         NOT NULL COMMENT '状态：0进行中/1已结束/2已过期',
    provider_session_token  VARCHAR(256)    DEFAULT NULL COMMENT '供应商会话令牌',
    free_spin_remaining     INT             DEFAULT 0 COMMENT '剩余免费旋转次数',
    total_bet               DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '会话累计投注',
    total_win               DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '会话累计派彩',
    started_at              DATETIME        DEFAULT NULL COMMENT '开始时间',
    ended_at                DATETIME        DEFAULT NULL COMMENT '结束时间',
    expired_at              DATETIME        NOT NULL COMMENT '过期时间',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_session_no (session_no),
    KEY idx_user_game_status (user_id, game_id, status),
    KEY idx_expired_at (expired_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子游戏会话';

CREATE TABLE IF NOT EXISTS slot_spin_record (
    id                      BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    spin_no                 VARCHAR(32)     NOT NULL COMMENT '旋转单号',
    session_id              BIGINT          NOT NULL COMMENT '游戏会话ID',
    user_id                 BIGINT          NOT NULL COMMENT '用户ID',
    game_id                 BIGINT          NOT NULL COMMENT '游戏ID',
    bet_amount              DECIMAL(18,4)   NOT NULL COMMENT '本次投注额',
    win_amount              DECIMAL(18,4)   NOT NULL DEFAULT 0.0000 COMMENT '本次派彩额',
    is_free_spin            TINYINT         NOT NULL DEFAULT 0 COMMENT '是否免费旋转：0否/1是',
    free_spin_remaining     INT             DEFAULT NULL COMMENT '旋转后剩余免费次数',
    result_symbols          JSON            DEFAULT NULL COMMENT '开奖符号结果JSON',
    status                  TINYINT         NOT NULL COMMENT '状态：0待确认/1已结算/2失败',
    debit_ledger_id         BIGINT          DEFAULT NULL COMMENT '扣款账变流水ID',
    win_ledger_id           BIGINT          DEFAULT NULL COMMENT '派彩账变流水ID',
    provider_transaction_id VARCHAR(64)     DEFAULT NULL COMMENT '供应商交易ID',
    created_at              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_spin_no (spin_no),
    UNIQUE KEY uk_provider_tx (provider_transaction_id),
    KEY idx_session_id (session_id),
    KEY idx_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子游戏旋转记录';

CREATE TABLE IF NOT EXISTS jackpot_record (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    jackpot_no      VARCHAR(32)     NOT NULL COMMENT '奖池中奖单号',
    game_id         BIGINT          NOT NULL COMMENT '游戏ID',
    user_id         BIGINT          NOT NULL COMMENT '用户ID',
    spin_id         BIGINT          NOT NULL COMMENT '关联旋转记录ID',
    jackpot_type    VARCHAR(32)     NOT NULL COMMENT '奖池类型：MINI/MINOR/MAJOR/GRAND等',
    jackpot_amount  DECIMAL(18,4)   NOT NULL COMMENT '中奖金额',
    pool_before     DECIMAL(18,4)   NOT NULL COMMENT '派奖前奖池余额',
    pool_after      DECIMAL(18,4)   NOT NULL COMMENT '派奖后奖池余额',
    status          TINYINT         NOT NULL COMMENT '状态：0待派彩/1已派彩',
    ledger_id       BIGINT          DEFAULT NULL COMMENT '派彩账变流水ID',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    paid_at         DATETIME        DEFAULT NULL COMMENT '派彩时间',
    UNIQUE KEY uk_jackpot_no (jackpot_no),
    UNIQUE KEY uk_spin_id (spin_id),
    KEY idx_user_id (user_id),
    KEY idx_game_id (game_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子游戏奖池中奖记录';

-- ==================== 彩票模块 ====================
CREATE TABLE IF NOT EXISTS lottery_order (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    order_no            VARCHAR(32)     NOT NULL COMMENT '投注单号',
    user_id             BIGINT          NOT NULL COMMENT '用户ID',
    lottery_type        VARCHAR(32)     NOT NULL COMMENT '彩种类型：SSQ/DLT等',
    period              VARCHAR(16)     NOT NULL COMMENT '投注期号',
    bet_numbers         VARCHAR(256)    NOT NULL COMMENT '投注号码',
    bet_count           INT             NOT NULL COMMENT '注数',
    multiple            INT             NOT NULL DEFAULT 1 COMMENT '倍数',
    amount              DECIMAL(18,4)   NOT NULL COMMENT '投注金额',
    is_chase            TINYINT         NOT NULL DEFAULT 0 COMMENT '是否追号：0否/1是',
    chase_id            VARCHAR(32)     DEFAULT NULL COMMENT '追号计划ID',
    chase_remaining     INT             DEFAULT NULL COMMENT '追号剩余期数',
    status              TINYINT         NOT NULL COMMENT '状态：0待开奖/1已中奖/2未中奖/3已取消',
    prize_level         INT             DEFAULT NULL COMMENT '中奖等级',
    prize_amount        DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '中奖金额',
    debit_ledger_id     BIGINT          DEFAULT NULL COMMENT '扣款账变流水ID',
    prize_ledger_id     BIGINT          DEFAULT NULL COMMENT '派奖账变流水ID',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_period (user_id, lottery_type, period),
    KEY idx_chase_id (chase_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='彩票投注订单';

CREATE TABLE IF NOT EXISTS lottery_result (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    lottery_type    VARCHAR(32)     NOT NULL COMMENT '彩种类型',
    period          VARCHAR(16)     NOT NULL COMMENT '开奖期号',
    draw_numbers    VARCHAR(256)    NOT NULL COMMENT '开奖号码',
    draw_time       DATETIME        NOT NULL COMMENT '开奖时间',
    source          VARCHAR(32)     DEFAULT NULL COMMENT '开奖数据来源',
    status          TINYINT         NOT NULL COMMENT '状态：0待确认/1已确认',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_type_period (lottery_type, period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='彩票开奖结果';

-- ==================== 代理模块 ====================
CREATE TABLE IF NOT EXISTS agent (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    user_id             BIGINT          NOT NULL COMMENT '关联用户ID',
    agent_code          VARCHAR(16)     NOT NULL COMMENT '代理邀请码',
    level               TINYINT         NOT NULL COMMENT '代理层级',
    parent_agent_id     BIGINT          DEFAULT NULL COMMENT '上级代理ID',
    commission_rate_l1  DECIMAL(8,4)   NOT NULL COMMENT '一级佣金比例',
    commission_rate_l2  DECIMAL(8,4)    DEFAULT NULL COMMENT '二级佣金比例',
    team_count          INT             DEFAULT 0 COMMENT '团队人数',
    total_bet_amount    DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '累计团队投注额',
    total_commission    DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '累计佣金收入',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0禁用/1启用',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_id (user_id),
    UNIQUE KEY uk_agent_code (agent_code),
    KEY idx_parent_agent_id (parent_agent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理账户（业务版）';

CREATE TABLE IF NOT EXISTS commission_record (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    commission_no       VARCHAR(32)     NOT NULL COMMENT '佣金单号',
    agent_id            BIGINT          NOT NULL COMMENT '代理ID',
    user_id             BIGINT          NOT NULL COMMENT '下级用户ID',
    source_order_no     VARCHAR(32)     NOT NULL COMMENT '来源投注单号',
    bet_amount          DECIMAL(18,4)   NOT NULL COMMENT '来源投注额',
    commission_rate     DECIMAL(8,4)    NOT NULL COMMENT '佣金比例',
    commission_amount   DECIMAL(18,4)   NOT NULL COMMENT '佣金金额',
    settle_period       VARCHAR(16)     NOT NULL COMMENT '结算周期',
    status              TINYINT         NOT NULL COMMENT '状态：0待结算/1已结算',
    ledger_id           BIGINT          DEFAULT NULL COMMENT '入账账变流水ID',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    settled_at          DATETIME        DEFAULT NULL COMMENT '结算时间',
    UNIQUE KEY uk_commission_no (commission_no),
    UNIQUE KEY uk_source_agent (source_order_no, agent_id),
    KEY idx_agent_period (agent_id, settle_period)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='代理佣金结算记录';

-- ==================== 活动模块 ====================
CREATE TABLE IF NOT EXISTS activity (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    activity_code   VARCHAR(32)     NOT NULL COMMENT '活动编码',
    activity_name   VARCHAR(128)    NOT NULL COMMENT '活动名称',
    activity_type   VARCHAR(32)     NOT NULL COMMENT '活动类型',
    description     TEXT            DEFAULT NULL COMMENT '活动说明',
    rules_json      JSON            NOT NULL COMMENT '活动规则JSON',
    start_time      DATETIME        NOT NULL COMMENT '开始时间',
    end_time        DATETIME        NOT NULL COMMENT '结束时间',
    budget          DECIMAL(18,4)   DEFAULT NULL COMMENT '活动预算',
    used_budget     DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '已用预算',
    status          TINYINT         NOT NULL COMMENT '状态：0草稿/1进行中/2已结束/3已停用',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_activity_code (activity_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='平台营销活动';

CREATE TABLE IF NOT EXISTS activity_record (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    record_no       VARCHAR(32)     NOT NULL COMMENT '参与记录编号',
    activity_id     BIGINT          NOT NULL COMMENT '活动ID',
    user_id         BIGINT          NOT NULL COMMENT '用户ID',
    progress_json   JSON            DEFAULT NULL COMMENT '进度明细JSON',
    target_amount   DECIMAL(18,4)   DEFAULT NULL COMMENT '目标金额/条件',
    current_amount  DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '当前完成金额',
    reward_amount   DECIMAL(18,4)   DEFAULT 0.0000 COMMENT '奖励金额',
    status          TINYINT         NOT NULL COMMENT '状态：0进行中/1已达标/2已领奖/3已失效',
    ledger_id       BIGINT          DEFAULT NULL COMMENT '奖励账变流水ID',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    rewarded_at     DATETIME        DEFAULT NULL COMMENT '领奖时间',
    UNIQUE KEY uk_record_no (record_no),
    UNIQUE KEY uk_activity_user (activity_id, user_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户活动参与记录';

-- ==================== 系统模块 ====================
CREATE TABLE IF NOT EXISTS operation_log (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    operator_id     BIGINT          NOT NULL COMMENT '操作员ID',
    operator_name   VARCHAR(64)     DEFAULT NULL COMMENT '操作员姓名',
    module          VARCHAR(32)     NOT NULL COMMENT '业务模块',
    action          VARCHAR(64)     NOT NULL COMMENT '操作动作',
    target_type     VARCHAR(32)     DEFAULT NULL COMMENT '操作对象类型',
    target_id       VARCHAR(64)     DEFAULT NULL COMMENT '操作对象ID',
    request_method  VARCHAR(8)      DEFAULT NULL COMMENT 'HTTP请求方法',
    request_url     VARCHAR(256)    DEFAULT NULL COMMENT '请求URL',
    request_params  TEXT            DEFAULT NULL COMMENT '请求参数',
    response_code   INT             DEFAULT NULL COMMENT '响应状态码',
    ip              VARCHAR(45)     DEFAULT NULL COMMENT '操作IP',
    user_agent      VARCHAR(256)    DEFAULT NULL COMMENT '客户端User-Agent',
    duration_ms     INT             DEFAULT NULL COMMENT '请求耗时毫秒',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_operator_id (operator_id),
    KEY idx_module_action (module, action),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作审计日志';
