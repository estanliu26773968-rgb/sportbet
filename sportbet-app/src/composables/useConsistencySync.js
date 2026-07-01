import { onShow } from '@dcloudio/uni-app'
import {
  fetchUserStateSnapshotSafe,
  reconcileOddsStoreFromSnapshot,
  createCrossPlatformValidator,
  buildStoreProjection,
} from '@sportbet/shared'
import { useUserStore, useWalletStore, useOddsStore, getWsManager } from '@sportbet/shared'

/**
 * App 断线重连 / 回前台时：以 server snapshot 为准 reconcile，防止 WS+本地 cache 分叉。
 */
export function useConsistencySync(options = {}) {
  const resolveMatchIds = () => {
    if (typeof options.getMatchIds === 'function') {
      return options.getMatchIds()
    }
    return options.matchIds ?? []
  }
  const validator = createCrossPlatformValidator({ topN: options.topN ?? 20 })
  const userStore = useUserStore()
  const walletStore = useWalletStore()
  const oddsStore = useOddsStore()
  const wsManager = getWsManager()

  async function syncFromServer(reason = 'manual') {
    if (!userStore.isLogin) return { skipped: true, reason: 'not-login' }

    const serverSnapshot = await fetchUserStateSnapshotSafe(userStore, {
      oddsMatchIds: resolveMatchIds(),
      betPageSize: options.betPageSize ?? 20,
      matchPageSize: options.matchPageSize ?? 10,
    })

    reconcileOddsStoreFromSnapshot(oddsStore, serverSnapshot)
    await walletStore.fetchFiatBalance()

    if (options.assertOnSync) {
      const clientProjection = buildStoreProjection({
        userStore,
        walletStore,
        oddsStore,
        matchIds: resolveMatchIds(),
      })
      return validator.validateClientAgainstServer({
        label: `app-sync/${reason}`,
        clientSnapshot: clientProjection,
        serverSnapshot,
        matchId: resolveMatchIds()[0],
      })
    }

    return { passed: true, reason, source: serverSnapshot.source }
  }

  async function onReconnect() {
    const status = wsManager.getStatus()
    if (status === 'connected' || status === 'reconnecting') {
      return syncFromServer('ws-reconnect')
    }
    return { skipped: true, reason: 'ws-not-ready' }
  }

  if (options.autoOnShow) {
    onShow(() => {
      if (userStore.isLogin && wsManager.isConnected()) {
        syncFromServer('app-show').catch(() => {})
      }
    })
  }

  return {
    syncFromServer,
    onReconnect,
  }
}
