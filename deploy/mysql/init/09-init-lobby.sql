-- ==================== 娱乐城大厅模块 ====================
USE sportbet;

CREATE TABLE IF NOT EXISTS lobby_category (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    code            VARCHAR(32)     NOT NULL COMMENT 'LOTTERY|SPORTS|LIVE|SLOT|FISHING|CHESS|ESPORTS|PROMO',
    name            VARCHAR(64)     NOT NULL COMMENT '分类名称',
    icon            VARCHAR(32)     NOT NULL DEFAULT '' COMMENT '图标标识',
    sort_order      INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态:1启用|0禁用',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_lobby_category_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='娱乐城分类';

CREATE TABLE IF NOT EXISTS lobby_provider (
    id                  BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    category_code       VARCHAR(32)     NOT NULL COMMENT '所属分类编码',
    code                VARCHAR(32)     NOT NULL COMMENT '平台/彩种编码',
    name                VARCHAR(64)     NOT NULL COMMENT '展示名称',
    logo_url            VARCHAR(256)    NOT NULL DEFAULT '' COMMENT 'Logo地址',
    provider_status     VARCHAR(16)     NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN|MAINTENANCE|CLOSED',
    online_count        INT             NOT NULL DEFAULT 0 COMMENT '在线人数',
    game_count          INT             NOT NULL DEFAULT 0 COMMENT '游戏数量',
    live_match_count    INT             NOT NULL DEFAULT 0 COMMENT '滚球赛事数',
    today_issue_count   INT             NOT NULL DEFAULT 0 COMMENT '今日期数',
    hot_label           VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '热门标签',
    route_path          VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '前端路由路径',
    sort_order          INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    status              TINYINT         NOT NULL DEFAULT 1 COMMENT '状态:1启用|0禁用',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_lobby_provider (category_code, code),
    KEY idx_lobby_provider_category (category_code, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='娱乐城平台/彩种';

CREATE TABLE IF NOT EXISTS lobby_recommend (
    id              BIGINT          NOT NULL PRIMARY KEY COMMENT '主键ID',
    recommend_type  VARCHAR(16)     NOT NULL COMMENT 'BANNER|LOTTERY|SPORTS|GAME|NOTICE',
    ref_code        VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '关联编码',
    title           VARCHAR(128)    NOT NULL COMMENT '标题',
    subtitle        VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '副标题',
    image_url       VARCHAR(256)    NOT NULL DEFAULT '' COMMENT '图片地址',
    route_path      VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '跳转路由',
    sort_order      INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态:1启用|0禁用',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_lobby_recommend_type (recommend_type, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='首页/大厅推荐';

INSERT INTO lobby_category (id, code, name, icon, sort_order) VALUES
    (900001, 'LOTTERY', '彩票中心', 'lottery', 1),
    (900002, 'SPORTS', '体育赛事', 'sports', 2),
    (900003, 'LIVE', '真人娱乐', 'live', 3),
    (900004, 'SLOT', '电子游戏', 'slot', 4),
    (900005, 'FISHING', '捕鱼游戏', 'fishing', 5),
    (900006, 'CHESS', '棋牌对战', 'chess', 6),
    (900007, 'ESPORTS', '电竞赛事', 'esports', 7),
    (900008, 'PROMO', '优惠活动', 'promo', 8)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO lobby_provider (id, category_code, code, name, logo_url, provider_status, online_count, game_count, live_match_count, today_issue_count, hot_label, route_path, sort_order) VALUES
    (910001, 'LOTTERY', 'CQSSC', '重庆时时彩', '/static/lobby/lottery/cqssc.png', 'OPEN', 1280, 0, 0, 288, '热门', '/pages/lottery/hall?code=CQSSC', 1),
    (910002, 'LOTTERY', 'TX5FC', '腾讯五分彩', '/static/lobby/lottery/tx5fc.png', 'OPEN', 860, 0, 0, 288, '热门', '/pages/lottery/hall?code=TX5FC', 2),
    (910003, 'LOTTERY', 'GZ5FC', '广州5分彩', '/static/lobby/lottery/gz5fc.png', 'OPEN', 520, 0, 0, 288, '', '/pages/lottery/hall?code=GZ5FC', 3),
    (910004, 'LOTTERY', 'BJPK10', '北京PK10', '/static/lobby/lottery/bjpk10.png', 'OPEN', 940, 0, 0, 179, '热门', '/pages/lottery/hall?code=BJPK10', 4),
    (910005, 'LOTTERY', 'XYFT', '幸运飞艇', '/static/lobby/lottery/xyft.png', 'OPEN', 710, 0, 0, 180, '', '/pages/lottery/hall?code=XYFT', 5),
    (910006, 'LOTTERY', 'XY28', '幸运28', '/static/lobby/lottery/xy28.png', 'OPEN', 1320, 0, 0, 480, '热门', '/pages/lottery/hall?code=XY28', 6),
    (910007, 'LOTTERY', 'AU5', '澳洲幸运5', '/static/lobby/lottery/au5.png', 'OPEN', 430, 0, 0, 288, '', '/pages/lottery/hall?code=AU5', 7),
    (910008, 'LOTTERY', 'CA28', '加拿大28', '/static/lobby/lottery/ca28.png', 'OPEN', 980, 0, 0, 480, '', '/pages/lottery/hall?code=CA28', 8),
    (910009, 'LOTTERY', 'FC3D', '福彩3D', '/static/lobby/lottery/fc3d.png', 'OPEN', 320, 0, 0, 1, '', '/pages/lottery/hall?code=FC3D', 9),
    (910010, 'LOTTERY', 'PL3', '排列三', '/static/lobby/lottery/pl3.png', 'OPEN', 280, 0, 0, 1, '', '/pages/lottery/hall?code=PL3', 10),
    (910011, 'LOTTERY', 'PL5', '排列五', '/static/lobby/lottery/pl5.png', 'OPEN', 260, 0, 0, 1, '', '/pages/lottery/hall?code=PL5', 11),
    (910012, 'LOTTERY', 'QLC', '七乐彩', '/static/lobby/lottery/qlc.png', 'OPEN', 150, 0, 0, 1, '', '/pages/lottery/hall?code=QLC', 12),
    (910013, 'LOTTERY', 'HK6', '香港六合彩', '/static/lobby/lottery/hk6.png', 'OPEN', 2100, 0, 0, 1, '热门', '/pages/lottery/hall?code=HK6', 13),
    (910014, 'LOTTERY', 'MO6', '澳门六合彩', '/static/lobby/lottery/mo6.png', 'OPEN', 1680, 0, 0, 1, '', '/pages/lottery/hall?code=MO6', 14),
    (910101, 'SPORTS', 'SPORT', 'Sport 体育', '/static/lobby/sports/sport.png', 'OPEN', 0, 0, 18, 0, '自营', '/pages/sports/index', 1),
    (910102, 'SPORTS', 'PANDA', '熊猫体育', '/static/lobby/sports/panda.png', 'OPEN', 0, 0, 42, 186, '', '/pages/sports/index?platform=PANDA', 2),
    (910103, 'SPORTS', 'SABA', '沙巴体育', '/static/lobby/sports/saba.png', 'OPEN', 0, 0, 35, 210, '热门', '/pages/sports/index?platform=SABA', 3),
    (910104, 'SPORTS', 'CROWN', '皇冠体育', '/static/lobby/sports/crown.png', 'OPEN', 0, 0, 28, 165, '', '/pages/sports/index?platform=CROWN', 4),
    (910105, 'SPORTS', 'BTI', 'BTI 体育', '/static/lobby/sports/bti.png', 'OPEN', 0, 0, 22, 142, '', '/pages/sports/index?platform=BTI', 5),
    (910106, 'SPORTS', 'IM', 'IM 体育', '/static/lobby/sports/im.png', 'OPEN', 0, 0, 31, 198, '', '/pages/sports/index?platform=IM', 6),
    (910201, 'LIVE', 'AG', 'AG真人', '/static/lobby/live/ag.png', 'OPEN', 1860, 0, 0, 0, '热门', '/pages/casino/hall?platform=AG', 1),
    (910202, 'LIVE', 'EVO', 'Evolution真人', '/static/lobby/live/evo.png', 'OPEN', 2240, 0, 0, 0, '热门', '/pages/casino/hall?platform=EVO', 2),
    (910203, 'LIVE', 'BBIN', 'BBIN真人', '/static/lobby/live/bbin.png', 'OPEN', 980, 0, 0, 0, '', '/pages/casino/hall?platform=BBIN', 3),
    (910204, 'LIVE', 'DG', 'DG真人', '/static/lobby/live/dg.png', 'OPEN', 760, 0, 0, 0, '', '/pages/casino/hall?platform=DG', 4),
    (910205, 'LIVE', 'WM', 'WM真人', '/static/lobby/live/wm.png', 'OPEN', 540, 0, 0, 0, '', '/pages/casino/hall?platform=WM', 5),
    (910206, 'LIVE', 'SEXY', 'Sexy真人', '/static/lobby/live/sexy.png', 'OPEN', 1120, 0, 0, 0, '', '/pages/casino/hall?platform=SEXY', 6),
    (910301, 'SLOT', 'PG', 'PG电子', '/static/lobby/slot/pg.png', 'OPEN', 0, 186, 0, 0, '热门', '/pages/slot/list?platform=PG', 1),
    (910302, 'SLOT', 'PP', 'PP电子', '/static/lobby/slot/pp.png', 'OPEN', 0, 142, 0, 0, '热门', '/pages/slot/list?platform=PP', 2),
    (910303, 'SLOT', 'AG_SLOT', 'AG电子', '/static/lobby/slot/ag.png', 'OPEN', 0, 98, 0, 0, '', '/pages/slot/list?platform=AG', 3),
    (910304, 'SLOT', 'CQ9', 'CQ9电子', '/static/lobby/slot/cq9.png', 'OPEN', 0, 76, 0, 0, '', '/pages/slot/list?platform=CQ9', 4),
    (910305, 'SLOT', 'JDB', 'JDB电子', '/static/lobby/slot/jdb.png', 'OPEN', 0, 64, 0, 0, '', '/pages/slot/list?platform=JDB', 5),
    (910306, 'SLOT', 'FC', 'FC电子', '/static/lobby/slot/fc.png', 'OPEN', 0, 52, 0, 0, '', '/pages/slot/list?platform=FC', 6),
    (910307, 'SLOT', 'KA', 'KA电子', '/static/lobby/slot/ka.png', 'OPEN', 0, 48, 0, 0, '', '/pages/slot/list?platform=KA', 7),
    (910308, 'SLOT', 'NETENT', 'NETENT', '/static/lobby/slot/netent.png', 'OPEN', 0, 88, 0, 0, '', '/pages/slot/list?platform=NETENT', 8),
    (910401, 'FISHING', 'AG_FISH', 'AG捕鱼', '/static/lobby/fishing/ag.png', 'OPEN', 620, 0, 0, 0, '热门', '/pages/fishing/hall?platform=AG', 1),
    (910402, 'FISHING', 'JDB_FISH', 'JDB捕鱼', '/static/lobby/fishing/jdb.png', 'OPEN', 480, 0, 0, 0, '', '/pages/fishing/hall?platform=JDB', 2),
    (910403, 'FISHING', 'CQ9_FISH', 'CQ9捕鱼', '/static/lobby/fishing/cq9.png', 'OPEN', 390, 0, 0, 0, '', '/pages/fishing/hall?platform=CQ9', 3),
    (910404, 'FISHING', 'FC_FISH', 'FC捕鱼', '/static/lobby/fishing/fc.png', 'OPEN', 310, 0, 0, 0, '', '/pages/fishing/hall?platform=FC', 4),
    (910405, 'FISHING', 'KA_FISH', 'KA捕鱼', '/static/lobby/fishing/ka.png', 'OPEN', 260, 0, 0, 0, '', '/pages/fishing/hall?platform=KA', 5),
    (910501, 'CHESS', 'KY', '开元棋牌', '/static/lobby/chess/ky.png', 'OPEN', 840, 0, 0, 0, '热门', '/pages/chess/hall?platform=KY', 1),
    (910502, 'CHESS', 'LEG', '乐游棋牌', '/static/lobby/chess/leg.png', 'OPEN', 620, 0, 0, 0, '', '/pages/chess/hall?platform=LEG', 2),
    (910503, 'CHESS', 'BL', '博乐棋牌', '/static/lobby/chess/bl.png', 'OPEN', 480, 0, 0, 0, '', '/pages/chess/hall?platform=BL', 3),
    (910504, 'CHESS', 'TM', '天美棋牌', '/static/lobby/chess/tm.png', 'OPEN', 360, 0, 0, 0, '', '/pages/chess/hall?platform=TM', 4),
    (910601, 'ESPORTS', 'LOL', '英雄联盟', '/static/lobby/esports/lol.png', 'OPEN', 0, 0, 6, 0, '热门', '/pages/esports/hall?game=LOL', 1),
    (910602, 'ESPORTS', 'DOTA2', 'DOTA2', '/static/lobby/esports/dota2.png', 'OPEN', 0, 0, 4, 0, '', '/pages/esports/hall?game=DOTA2', 2),
    (910603, 'ESPORTS', 'CSGO', 'CSGO', '/static/lobby/esports/csgo.png', 'OPEN', 0, 0, 5, 0, '', '/pages/esports/hall?game=CSGO', 3),
    (910604, 'ESPORTS', 'WZRY', '王者荣耀', '/static/lobby/esports/wzry.png', 'OPEN', 0, 0, 8, 0, '热门', '/pages/esports/hall?game=WZRY', 4),
    (910605, 'ESPORTS', 'PUBG', 'PUBG', '/static/lobby/esports/pubg.png', 'OPEN', 0, 0, 3, 0, '', '/pages/esports/hall?game=PUBG', 5),
    (910701, 'PROMO', 'WELCOME', '新用户礼包', '/static/lobby/promo/welcome.png', 'OPEN', 0, 0, 0, 0, '限时', '/pages/promotion/index', 1),
    (910702, 'PROMO', 'REBATE', '每日返水', '/static/lobby/promo/rebate.png', 'OPEN', 0, 0, 0, 0, '', '/pages/promotion/index', 2)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO lobby_recommend (id, recommend_type, ref_code, title, subtitle, image_url, route_path, sort_order) VALUES
    (920001, 'BANNER', 'B1', '黑金尊享 · 新会员礼遇', '首充加赠最高888元', '/static/banner/b1.jpg', '/pages/promotion/index', 1),
    (920002, 'BANNER', 'B2', '体育滚球 实时赔率', '热门赛事天天有', '/static/banner/b2.jpg', '/pages/sports/index', 2),
    (920003, 'BANNER', 'B3', '真人荷官 24H在线', 'AG / Evolution 同台竞技', '/static/banner/b3.jpg', '/pages/lobby/index?cat=LIVE', 3),
    (920004, 'NOTICE', 'N1', '系统公告', '娱乐城正式版上线，欢迎体验', '', '', 1),
    (920101, 'LOTTERY', 'CQSSC', '重庆时时彩', '热门彩种', '/static/lobby/lottery/cqssc.png', '/pages/lottery/hall?code=CQSSC', 1),
    (920102, 'LOTTERY', 'HK6', '香港六合彩', '今晚开奖', '/static/lobby/lottery/hk6.png', '/pages/lottery/hall?code=HK6', 2),
    (920103, 'LOTTERY', 'XY28', '幸运28', '高频开奖', '/static/lobby/lottery/xy28.png', '/pages/lottery/hall?code=XY28', 3),
    (920201, 'SPORTS', 'SPORT', 'Sport 体育', '18场滚球', '/static/lobby/sports/sport.png', '/pages/sports/index', 1),
    (920202, 'SPORTS', 'SABA', '沙巴体育', '210场赛事', '/static/lobby/sports/saba.png', '/pages/sports/index?platform=SABA', 2),
    (920301, 'GAME', 'PG', 'PG电子', '186款游戏', '/static/lobby/slot/pg.png', '/pages/slot/list?platform=PG', 1),
    (920302, 'GAME', 'EVO', 'Evolution真人', '2240人在线', '/static/lobby/live/evo.png', '/pages/casino/hall?platform=EVO', 2)
ON DUPLICATE KEY UPDATE title = VALUES(title);
