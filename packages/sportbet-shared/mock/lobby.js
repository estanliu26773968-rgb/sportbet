/** Offline fallback when lobby API is unavailable */

export const MOCK_CATEGORIES = [
  { code: 'LOTTERY', name: '彩票中心', icon: 'lottery', sortOrder: 1 },
  { code: 'SPORTS', name: '体育赛事', icon: 'sports', sortOrder: 2 },
  { code: 'LIVE', name: '真人娱乐', icon: 'live', sortOrder: 3 },
  { code: 'SLOT', name: '电子游戏', icon: 'slot', sortOrder: 4 },
  { code: 'FISHING', name: '捕鱼游戏', icon: 'fishing', sortOrder: 5 },
  { code: 'CHESS', name: '棋牌对战', icon: 'chess', sortOrder: 6 },
  { code: 'ESPORTS', name: '电竞赛事', icon: 'esports', sortOrder: 7 },
  { code: 'PROMO', name: '优惠活动', icon: 'promo', sortOrder: 8 },
]

export const MOCK_PROVIDERS = {
  LOTTERY: [
    { code: 'CQSSC', name: '重庆时时彩', status: 'OPEN', statusLabel: '开放中', onlineCount: 1280, todayIssueCount: 288, hotLabel: '热门', routePath: '' },
    { code: 'HK6', name: '香港六合彩', status: 'OPEN', statusLabel: '开放中', onlineCount: 2100, todayIssueCount: 1, hotLabel: '热门', routePath: '' },
    { code: 'XY28', name: '幸运28', status: 'OPEN', statusLabel: '开放中', onlineCount: 1320, todayIssueCount: 480, hotLabel: '热门', routePath: '' },
  ],
  SPORTS: [
    { code: 'SPORT', name: 'Sport 体育', status: 'OPEN', statusLabel: '开放中', liveMatchCount: 18, hotLabel: '自营', routePath: '/pages/sports/index' },
    { code: 'SABA', name: '沙巴体育', status: 'OPEN', statusLabel: '开放中', liveMatchCount: 35, hotLabel: '热门', routePath: '/pages/sports/index' },
  ],
  LIVE: [
    { code: 'AG', name: 'AG真人', status: 'OPEN', statusLabel: '开放中', onlineCount: 1860, hotLabel: '热门', routePath: '' },
    { code: 'EVO', name: 'Evolution真人', status: 'OPEN', statusLabel: '开放中', onlineCount: 2240, hotLabel: '热门', routePath: '' },
  ],
  SLOT: [
    { code: 'PG', name: 'PG电子', status: 'OPEN', statusLabel: '开放中', gameCount: 186, hotLabel: '热门', routePath: '' },
    { code: 'PP', name: 'PP电子', status: 'OPEN', statusLabel: '开放中', gameCount: 142, hotLabel: '热门', routePath: '' },
  ],
}

export const MOCK_RECOMMEND = {
  BANNER: [
    { type: 'BANNER', title: '黑金尊享 · 新会员礼遇', subtitle: '首充加赠最高888元', imageUrl: 'lobby/banner-promo.svg', routePath: '/pages/promotion/index' },
    { type: 'BANNER', title: '体育滚球 实时赔率', subtitle: '热门赛事天天有', imageUrl: 'lobby/banner-sports.svg', routePath: '/pages/sports/index' },
  ],
  NOTICE: [
    { type: 'NOTICE', title: '系统公告', subtitle: '娱乐城正式版上线，欢迎体验', imageUrl: 'defaults/image.svg', routePath: '' },
  ],
  LOTTERY: MOCK_PROVIDERS.LOTTERY.slice(0, 3).map((p) => ({ type: 'LOTTERY', refCode: p.code, title: p.name, subtitle: '热门彩种', imageUrl: 'defaults/game-thumb.svg', routePath: '' })),
  SPORTS: MOCK_PROVIDERS.SPORTS.map((p) => ({ type: 'SPORTS', refCode: p.code, title: p.name, subtitle: `${p.liveMatchCount || 0}场滚球`, imageUrl: 'lobby/banner-sports.svg', routePath: p.routePath })),
  GAME: [
    { type: 'GAME', refCode: 'PG', title: 'PG电子', subtitle: '186款游戏', imageUrl: 'defaults/game-thumb.svg', routePath: '' },
    { type: 'GAME', refCode: 'EVO', title: 'Evolution真人', subtitle: '2240人在线', imageUrl: 'lobby/banner-casino.svg', routePath: '' },
  ],
}
