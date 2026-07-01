USE sportbet;

-- Repair seed Chinese text corrupted by non-utf8 import (PowerShell pipe / wrong client charset).
-- Safe to re-run.

-- activity (descriptions may become '?' when charset is wrong)
UPDATE activity SET activity_name = '首充送彩金', description = '首次充值满1000送88彩金'
WHERE activity_code = 'FIRST_DEPOSIT_2026';
UPDATE activity SET activity_name = '每日签到', description = '连续签到奖励，断签重新累计'
WHERE activity_code = 'DAILY_CHECKIN_2026';
UPDATE activity SET activity_name = '充值返利', description = '每日累计充值达标返利，每日仅领一次'
WHERE activity_code = 'DEPOSIT_CASHBACK_2026';
UPDATE activity SET activity_name = '流水活动', description = '有效投注流水达标自动派奖'
WHERE activity_code = 'TURNOVER_BONUS_2026';
UPDATE activity SET activity_name = '邀请奖励', description = '被邀请人注册并完成首充后，邀请人与被邀请人双方获奖'
WHERE activity_code = 'INVITE_REWARD_2026';

-- baccarat tables
UPDATE baccarat_table SET
    table_name = '经典百家乐A厅', dealer_name = '荷官小美'
WHERE id = 70001;
UPDATE baccarat_table SET
    table_name = '极速百家乐', dealer_name = '荷官安娜'
WHERE id = 70002;
UPDATE baccarat_table SET
    table_name = '经典百家乐B厅', dealer_name = '荷官Linda'
WHERE id = 70003;
UPDATE baccarat_table SET
    table_name = '旗舰厅百家乐', dealer_name = '荷官Royal'
WHERE id = 70004;

UPDATE casino_table ct
JOIN baccarat_table bt ON ct.id = bt.id
SET ct.table_name = bt.table_name, ct.dealer_name = bt.dealer_name
WHERE ct.game_type = 'BACCARAT';

-- sports seed matches
UPDATE match_info SET league_name = '英超', home_team = '曼联', away_team = '利物浦' WHERE id = 50001;
UPDATE match_info SET league_name = '西甲', home_team = '皇马', away_team = '巴萨' WHERE id = 50002;
UPDATE match_info SET league_name = '德甲', home_team = '拜仁', away_team = '多特' WHERE id = 50003;
UPDATE match_info SET league_name = '意甲', home_team = '尤文', away_team = '国米' WHERE id = 50004;
UPDATE match_info SET league_name = '法甲', home_team = '巴黎', away_team = '马赛' WHERE id = 50005;
UPDATE match_info SET league_name = 'NBA', home_team = '湖人', away_team = '勇士' WHERE id = 10001;
UPDATE match_info SET league_name = 'NBA', home_team = '凯尔特人', away_team = '热火' WHERE id = 10002;
UPDATE match_info SET league_name = 'NBA', home_team = '雄鹿', away_team = '尼克斯' WHERE id = 10003;

-- operation admin demo seed
UPDATE account_change_log SET remark = '银行卡充值' WHERE id = 930001;
UPDATE account_change_log SET remark = '体育下注' WHERE id = 930002;
UPDATE account_change_log SET remark = '签到奖励' WHERE id = 930003;

-- promotion reward activity
UPDATE promotion_reward_activity SET
    activity_name = '默认推荐活动',
    remark = '由原固定三档规则迁移'
WHERE id = 120000001;

-- config center
UPDATE config_center SET remark = '单日提现限额' WHERE config_key = 'withdraw.daily.limit';
UPDATE config_center SET remark = '单笔提现上限' WHERE config_key = 'withdraw.single.max';
UPDATE config_center SET remark = '提现风控审核阈值' WHERE config_key = 'risk.withdraw.score.threshold';
UPDATE config_center SET remark = '自动冻结阈值' WHERE config_key = 'risk.freeze.score.threshold';
UPDATE config_center SET remark = 'VIP成长值开关' WHERE config_key = 'vip.growth.enabled';
UPDATE config_center SET remark = '默认佣金比例' WHERE config_key = 'agent.commission.rate.default';
UPDATE config_center SET remark = '活动总开关' WHERE config_key = 'activity.global.enabled';
UPDATE config_center SET remark = '网关全局限流QPS' WHERE config_key = 'gateway.rate.limit.qps';

-- message templates
UPDATE message_template SET template_name = '充值到账', title_template = '充值到账通知',
    content_template = '用户 {{username}} 充值 {{amount}} 元已到账，订单号 {{orderNo}}，时间 {{time}}', remark = '充值成功通知'
WHERE id = 170002;
UPDATE message_template SET template_name = '提现到账', title_template = '提现到账通知',
    content_template = '用户 {{username}} 提现 {{amount}} 元已到账，订单号 {{orderNo}}，时间 {{time}}', remark = '提现成功通知'
WHERE id = 170003;
UPDATE message_template SET template_name = '注单结算', title_template = '注单结算通知',
    content_template = '您的注单 {{orderNo}} 已结算，输赢 {{amount}} 元，时间 {{time}}', remark = '投注结算通知'
WHERE id = 170004;
UPDATE message_template SET template_name = '活动奖励', title_template = '活动奖励到账',
    content_template = '恭喜您获得活动奖励 {{amount}} 元，时间 {{time}}', remark = '活动奖励通知'
WHERE id = 170005;
UPDATE message_template SET template_name = '佣金到账', title_template = '佣金到账通知',
    content_template = '您的代理佣金 {{amount}} 元已到账，时间 {{time}}', remark = '佣金到账通知'
WHERE id = 170006;
UPDATE message_template SET template_name = 'VIP升级', title_template = 'VIP等级升级',
    content_template = '恭喜 {{username}} 升级至 {{level}}，时间 {{time}}', remark = 'VIP升级通知'
WHERE id = 170007;
UPDATE message_template SET template_name = 'VIP礼金', title_template = 'VIP礼金到账',
    content_template = '您的VIP礼金 {{amount}} 元已发放，时间 {{time}}', remark = 'VIP礼金通知'
WHERE id = 170008;
UPDATE message_template SET template_name = '账户风控', title_template = '账户安全提醒',
    content_template = '您的账户因风控原因已被限制，原因：{{reason}}，时间 {{time}}', remark = '风控冻结通知'
WHERE id = 170009;

-- rbac roles (in case partial import)
UPDATE sys_role SET role_name = '超级管理员', remark = '拥有全部权限' WHERE role_code = 'SUPER_ADMIN';
UPDATE sys_role SET role_name = '平台管理员', remark = '平台管理' WHERE role_code = 'ADMIN';
UPDATE sys_role SET role_name = '财务', remark = '财务审核与报表' WHERE role_code = 'FINANCE';
UPDATE sys_role SET role_name = '风控', remark = '风控监控与审核' WHERE role_code = 'RISK';
UPDATE sys_role SET role_name = '运营', remark = '运营配置与活动' WHERE role_code = 'OPERATOR';
UPDATE sys_role SET role_name = '审计', remark = '只读审计' WHERE role_code = 'AUDITOR';
UPDATE sys_role SET role_name = '客服', remark = '客服查询' WHERE role_code = 'CUSTOMER_SERVICE';

-- agent commission
UPDATE agent_level SET remark = '普通代理默认比例' WHERE id = 130001;
UPDATE agent_level SET remark = '高级代理默认比例' WHERE id = 130002;
UPDATE agent_level SET remark = '超级代理默认比例' WHERE id = 130003;
UPDATE agent_level SET remark = '合伙人默认比例' WHERE id = 130004;
UPDATE agent_commission_config SET config_name = '默认佣金规则', remark = '有效投注+净亏损混合模式，每日结算' WHERE id = 130100001;

-- vip
UPDATE vip_growth_config SET source_name = '充值', remark = '充值100元=10成长值' WHERE id = 140001;
UPDATE vip_growth_config SET source_name = '投注', remark = '投注100元=0.5成长值' WHERE id = 140002;
UPDATE vip_growth_config SET source_name = '有效投注', remark = '有效投注100元=1成长值' WHERE id = 140003;
UPDATE vip_growth_config SET source_name = '活动奖励', remark = '活动奖励100元=5成长值' WHERE id = 140004;
UPDATE vip_level SET remark = '注册默认等级' WHERE id = 140101;

-- promotion reward config
UPDATE promotion_reward_config SET remark = '推荐3名直属会员，每人流水300，奖励50元' WHERE id = 110001;
UPDATE promotion_reward_config SET remark = '推荐5名直属会员，每人流水500，奖励100元' WHERE id = 110002;
UPDATE promotion_reward_config SET remark = '推荐10名直属会员，每人流水1000，奖励300元' WHERE id = 110003;

-- reward issue demo
UPDATE reward_issue_record SET remark = '2026-05推荐鼓励金' WHERE id = 934001;
UPDATE reward_issue_record SET remark = '每日签到' WHERE id = 934002;
UPDATE reward_issue_record SET remark = '体育返水' WHERE id = 934003;

-- platform / i18n (INSERT IGNORE rows need explicit UPDATE)
UPDATE sys_tenant SET tenant_name = '默认租户' WHERE id = 1;
UPDATE tenant_currency SET currency_name = '人民币' WHERE id = 1;
UPDATE tenant_currency SET currency_name = '泰达币' WHERE id = 2;
UPDATE tenant_currency SET currency_name = '美元' WHERE id = 3;
UPDATE feature_toggle SET feature_name = '新赔率引擎' WHERE id = 1;
UPDATE feature_toggle SET feature_name = '全局活动开关' WHERE id = 2;
UPDATE feature_toggle SET feature_name = 'VIP成长体系' WHERE id = 3;
UPDATE i18n_message SET message_value = '余额不足' WHERE id = 1;
UPDATE i18n_message SET message_value = '下注成功' WHERE id = 5;
UPDATE i18n_message SET message_value = 'ยอดเงินไม่เพียงพอ' WHERE id = 3;
UPDATE i18n_message SET message_value = 'Số dư không đủ' WHERE id = 4;

-- message template system announce
UPDATE message_template SET template_name = '系统公告', remark = '系统公告通用模板' WHERE id = 170001;

-- operation audit log demo JSON
UPDATE operation_log SET request_params = '{"userId":20001,"remark":"审核通过"}' WHERE id = 920002;
UPDATE operation_log SET request_params = '{"userId":20001,"amount":100,"direction":"IN","reason":"活动补偿"}' WHERE id = 920003;
UPDATE operation_log SET request_params = '{"userId":20002,"remark":"资料不符"}' WHERE id = 920004;

-- lobby recommend subtitles
UPDATE lobby_recommend SET subtitle = '首充加赠最高888元' WHERE id = 920001;
UPDATE lobby_recommend SET subtitle = '热门赛事天天有' WHERE id = 920002;
UPDATE lobby_recommend SET subtitle = 'AG / Evolution 同台竞技' WHERE id = 920003;
UPDATE lobby_recommend SET subtitle = '娱乐城正式版上线，欢迎体验' WHERE id = 920004;
UPDATE lobby_recommend SET subtitle = '热门彩种' WHERE id = 920101;
UPDATE lobby_recommend SET subtitle = '今晚开奖' WHERE id = 920102;
UPDATE lobby_recommend SET subtitle = '高频开奖' WHERE id = 920103;
UPDATE lobby_recommend SET subtitle = '18场滚球' WHERE id = 920201;
UPDATE lobby_recommend SET subtitle = '210场赛事' WHERE id = 920202;
UPDATE lobby_recommend SET subtitle = '186款游戏' WHERE id = 920301;
UPDATE lobby_recommend SET subtitle = '2240人在线' WHERE id = 920302;

-- lobby provider hot labels
UPDATE lobby_provider SET hot_label = '热门' WHERE id IN (910001,910002,910004,910006,910013,910103,910201,910202,910301,910302,910401,910501,910601,910604);
UPDATE lobby_provider SET hot_label = '自营' WHERE id = 910101;
UPDATE lobby_provider SET hot_label = '限时' WHERE id = 910701;
