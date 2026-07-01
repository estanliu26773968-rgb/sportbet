/**
 * Native WebSocket wrapper: events + auto reconnect
 */
export class WsClient {
  constructor(url, options = {}) {
    this.url = url
    this.reconnectDelay = options.reconnectDelay ?? 3000
    this.maxReconnectDelay = options.maxReconnectDelay ?? 15000
    this.ws = null
    this.listeners = new Map()
    this.reconnectTimer = null
    this._manualClose = false
    this.currentDelay = this.reconnectDelay
  }

  get manualClose() {
    return this._manualClose
  }

  on(event, handler) {
    if (!this.listeners.has(event)) {
      this.listeners.set(event, new Set())
    }
    this.listeners.get(event).add(handler)
    return () => this.off(event, handler)
  }

  off(event, handler) {
    const handlers = this.listeners.get(event)
    if (handlers) {
      handlers.delete(handler)
    }
  }

  removeAllListeners() {
    this.listeners.clear()
  }

  emit(event, payload) {
    const handlers = this.listeners.get(event)
    if (!handlers) {
      return
    }
    handlers.forEach((handler) => {
      try {
        handler(payload)
      } catch (error) {
        console.error(`[WsClient] handler error on "${event}"`, error)
      }
    })
  }

  connect() {
    if (this.ws) {
      const state = this.ws.readyState
      if (state === WebSocket.OPEN || state === WebSocket.CONNECTING) {
        return
      }
      this.detachSocketHandlers(this.ws)
      if (state !== WebSocket.CLOSED) {
        this.ws.close()
      }
      this.ws = null
    }

    this._manualClose = false
    this.clearReconnectTimer()

    if (import.meta.env?.DEV) {
      console.info('[WsClient] connecting ->', this.url)
    }

    this.ws = new WebSocket(this.url)
    this.emit('connecting')

    this.ws.onopen = () => {
      this.currentDelay = this.reconnectDelay
      this.emit('open')
      if (import.meta.env?.DEV) {
        console.info('[WsClient] connected')
      }
    }

    this.ws.onmessage = (event) => {
      this.emit('message', event.data)
    }

    this.ws.onerror = (error) => {
      this.emit('error', error)
      if (import.meta.env?.DEV) {
        console.warn('[WsClient] error', error)
      }
    }

    this.ws.onclose = (event) => {
      this.emit('close', event)
      this.ws = null
      if (!this._manualClose) {
        this.scheduleReconnect()
      }
    }
  }

  disconnect() {
    this._manualClose = true
    this.clearReconnectTimer()
    if (this.ws) {
      this.detachSocketHandlers(this.ws)
      this.ws.close()
      this.ws = null
    }
    this.emit('disconnected')
  }

  detachSocketHandlers(socket) {
    socket.onopen = null
    socket.onmessage = null
    socket.onerror = null
    socket.onclose = null
  }

  send(data) {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) {
      return false
    }
    const payload = typeof data === 'string' ? data : JSON.stringify(data)
    this.ws.send(payload)
    return true
  }

  get readyState() {
    return this.ws?.readyState ?? WebSocket.CLOSED
  }

  get isConnected() {
    return this.readyState === WebSocket.OPEN
  }

  scheduleReconnect() {
    if (this._manualClose || this.reconnectTimer) {
      return
    }
    this.emit('reconnecting', { delay: this.currentDelay })
    if (import.meta.env?.DEV) {
      console.info(`[WsClient] reconnect in ${this.currentDelay}ms`)
    }
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect()
    }, this.currentDelay)
    this.currentDelay = Math.min(this.currentDelay * 1.5, this.maxReconnectDelay)
  }

  clearReconnectTimer() {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
  }
}
