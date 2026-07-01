export { initPlatform, getPlatform, isPlatformReady } from './platform/index.js'
export { uniPlatform } from './platform/uni.js'
export { webPlatform } from './platform/web.js'

export * as authApi from './api/auth.js'
export * as userApi from './api/user.js'
export * as walletApi from './api/wallet.js'
export * as paymentApi from './api/payment.js'
export * as sportsbookApi from './api/sportsbook.js'
export * as reportApi from './api/report.js'
export * as lobbyApi from './api/lobby.js'
export * as promotionApi from './api/promotion.js'
export * as agentCommissionApi from './api/agentCommission.js'
export * as vipApi from './api/vip.js'
export * as messageApi from './api/message.js'

export { useUserStore } from './stores/user.js'
export { useWalletStore } from './stores/wallet.js'
export { useOddsStore } from './stores/odds.js'
export { useReportStore } from './stores/report.js'
export { useLobbyStore } from './stores/lobby.js'
export { usePromotionStore } from './stores/promotion.js'

export { getWsManager, resolveWsOddsUrl } from './websocket/wsManager.js'
export { formatMoney, formatDateTime } from './utils/format.js'
export { resolveUserId, getUserIdFromToken } from './utils/userId.js'
export { setUnauthorizedHandler } from './utils/request.js'
export {
  STATIC_DEFAULTS,
  getStaticBaseUrl,
  getStaticVersion,
  getStaticUrl,
  resolveImageUrl,
  getDefaultStaticUrl,
  handleStaticImageError,
} from './utils/staticUrl.js'

export * from './consistency/index.js'
export { getUserStateSnapshot } from './api/snapshot.js'
export {
  REPORT_TABS,
  DATE_PRESETS,
  PRODUCT_TYPE_OPTIONS,
  GAME_CATEGORY_OPTIONS,
  GAME_PLATFORM_OPTIONS,
  resolveDateRange,
} from './types/report.js'
export {
  LOBBY_CATEGORY_ICONS,
  QUICK_ENTRY_ITEMS,
  PROFILE_MENU_ITEMS,
  PROMOTION_REPORT_MENUS,
} from './types/lobby.js'
export {
  PROMOTION_REWARD_DISPLAY_STATUS,
  PROMOTION_REWARD_RECORD_STATUS,
  PROMOTION_REWARD_CONFIG_STATUS,
  PROMOTION_REWARD_ACTIVITY_STATUS,
  PROMOTION_REWARD_RISK_STATUS,
} from './types/promotion-reward.js'

import { setUnauthorizedHandler as bindUnauthorizedHandler } from './utils/request.js'
import { getPlatform } from './platform/index.js'

export function setupSportbetAuth(userStore) {
  bindUnauthorizedHandler(async () => {
    userStore.logoutLocal()
    getPlatform().navigateToLogin('')
  })
}
