import { WsClient } from '@/websocket/wsClient'
import { useOddsStore } from '@/stores/odds'

let managerInstance = null

export function resolveWsOddsUrl() {
  const envUrl = import.meta.env.VITE_WS_ODDS_URL
  if (envUrl) {
    return envUrl
  }
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}/ws/odds`
}

class WsManager {
  constructor() {
    this.client = null
    this.refCount = 0
    this.unsubscribes = []
    this.connectionStatus = 'idle'
    this.statusListeners = new Set()
    this.onVisibilityChange = this.onVisibilityChange.bind(this)
    this.visibilityBound = false
    this.pendingOddsUpdates = []
    this.pendingMatchUpdates = []
    this.flushScheduled = false
    this.flushFrameId = null
  }

  connect() {
    this.refCount += 1
    this.bindVisibilityHandler()

    if (this.client) {
      if (!this.client.isConnected && this.client.readyState === WebSocket.CLOSED) {
        this.client.connect()
      }
      return
    }

    const url = resolveWsOddsUrl()
    this.client = new WsClient(url)
    this.unsubscribes = [
      this.client.on('message', (raw) => this.handleMessage(raw)),
      this.client.on('open', () => this.setStatus('connected')),
      this.client.on('connecting', () => this.setStatus('connecting')),
      this.client.on('reconnecting', () => this.setStatus('reconnecting')),
      this.client.on('close', () => {
        if (!this.client?.manualClose) {
          this.setStatus('reconnecting')
        }
      }),
      this.client.on('disconnected', () => this.setStatus('disconnected')),
    ]

    this.client.connect()
  }

  disconnect() {
    this.refCount = Math.max(0, this.refCount - 1)
    if (this.refCount > 0) {
      return
    }
    this.forceDisconnect()
  }

  forceDisconnect() {
    this.refCount = 0
    this.unbindVisibilityHandler()
    this.cancelPendingFlush()
    this.teardownClient()
    this.setStatus('disconnected')
  }

  cancelPendingFlush() {
    if (this.flushFrameId != null) {
      cancelAnimationFrame(this.flushFrameId)
      this.flushFrameId = null
    }
    this.flushScheduled = false
    this.pendingOddsUpdates = []
    this.pendingMatchUpdates = []
  }

  teardownClient() {
    this.unsubscribes.forEach((off) => off())
    this.unsubscribes = []
    if (this.client) {
      this.client.disconnect()
      this.client.removeAllListeners()
      this.client = null
    }
  }

  bindVisibilityHandler() {
    if (this.visibilityBound || typeof document === 'undefined') {
      return
    }
    document.addEventListener('visibilitychange', this.onVisibilityChange)
    this.visibilityBound = true
  }

  unbindVisibilityHandler() {
    if (!this.visibilityBound || typeof document === 'undefined') {
      return
    }
    document.removeEventListener('visibilitychange', this.onVisibilityChange)
    this.visibilityBound = false
  }

  onVisibilityChange() {
    if (document.visibilityState !== 'visible' || this.refCount === 0 || !this.client) {
      return
    }
    if (this.client.manualClose || this.client.isConnected) {
      return
    }
    if (this.client.readyState === WebSocket.CONNECTING) {
      return
    }
    this.client.clearReconnectTimer()
    this.client.connect()
  }

  onStatusChange(listener) {
    this.statusListeners.add(listener)
    listener(this.connectionStatus)
    return () => this.statusListeners.delete(listener)
  }

  setStatus(status) {
    this.connectionStatus = status
    this.statusListeners.forEach((listener) => listener(status))
  }

  getStatus() {
    return this.connectionStatus
  }

  isConnected() {
    return this.client?.isConnected ?? false
  }

  getDebugMetrics() {
    return {
      refCount: this.refCount,
      connectionStatus: this.connectionStatus,
      wsReadyState: this.client?.readyState ?? WebSocket.CLOSED,
      statusListenerCount: this.statusListeners.size,
      pendingOdds: this.pendingOddsUpdates.length,
      pendingMatches: this.pendingMatchUpdates.length,
    }
  }

  handleMessage(raw) {
    let payload
    try {
      payload = JSON.parse(raw)
    } catch {
      if (import.meta.env.DEV) {
        console.warn('[WsManager] invalid JSON message', raw)
      }
      return
    }

    const { type, data } = payload || {}
    if (!data) {
      return
    }

    switch (type) {
      case 'ODDS_UPDATE':
        this.pendingOddsUpdates.push(data)
        this.scheduleFlush()
        break
      case 'MATCH_UPDATE':
        this.pendingMatchUpdates.push(data)
        this.scheduleFlush()
        break
      default:
        break
    }
  }

  scheduleFlush() {
    if (this.flushScheduled) {
      return
    }
    this.flushScheduled = true
    this.flushFrameId = requestAnimationFrame(() => {
      this.flushScheduled = false
      this.flushFrameId = null
      this.flushPendingUpdates()
    })
  }

  flushPendingUpdates() {
    if (!this.pendingOddsUpdates.length && !this.pendingMatchUpdates.length) {
      return
    }

    const oddsStore = useOddsStore()
    const oddsUpdates = this.pendingOddsUpdates
    const matchUpdates = this.pendingMatchUpdates
    this.pendingOddsUpdates = []
    this.pendingMatchUpdates = []

    const latestOdds = new Map()
    for (const data of oddsUpdates) {
      if (data?.oddsId) {
        latestOdds.set(data.oddsId, data)
      }
    }
    for (const data of latestOdds.values()) {
      oddsStore.updateOdds(data)
    }

    const latestMatches = new Map()
    for (const data of matchUpdates) {
      if (data?.matchId) {
        latestMatches.set(data.matchId, data)
      }
    }
    for (const data of latestMatches.values()) {
      oddsStore.updateMatchStatus(data)
    }
  }
}

export function getWsManager() {
  if (!managerInstance) {
    managerInstance = new WsManager()
  }
  return managerInstance
}

export function getStressMetrics() {
  const oddsStore = useOddsStore()
  return {
    ws: getWsManager().getDebugMetrics(),
    store: {
      oddsMapSize: Object.keys(oddsStore.oddsMap).length,
      matchMapSize: Object.keys(oddsStore.matchMap).length,
      matchOrderSize: Object.keys(oddsStore.matchOddsOrder).length,
    },
  }
}

if (import.meta.env.DEV) {
  window.__SPORTBET_STRESS__ = {
    getStressMetrics,
    getWsManager,
    injectOddsBurst(count = 10) {
      const store = useOddsStore()
      const ids = Object.keys(store.oddsMap)
      if (!ids.length) {
        return 0
      }
      let injected = 0
      for (let i = 0; i < count; i += 1) {
        const oddsId = Number(ids[i % ids.length])
        const item = store.oddsMap[oddsId]
        if (!item) {
          continue
        }
        const base = Number(item.odds) || 2
        const delta = (Math.random() * 0.18 + 0.01) * (Math.random() > 0.5 ? 1 : -1)
        store.updateOdds({
          oddsId,
          matchId: item.matchId,
          market: item.marketType || item.market,
          selection: item.selection,
          odds: Math.max(1.01, Math.min(10, base + delta)),
          status: ['OPEN', 'OPEN', 'OPEN', 'SUSPENDED'][Math.floor(Math.random() * 4)],
          version: Date.now() + i,
        })
        injected += 1
      }
      return injected
    },
  }
}
