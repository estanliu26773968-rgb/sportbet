let platformInstance = null

export function initPlatform(adapter) {
  platformInstance = adapter
}

export function getPlatform() {
  if (!platformInstance) {
    throw new Error('[sportbet-shared] platform adapter not initialized')
  }
  return platformInstance
}

export function isPlatformReady() {
  return platformInstance != null
}
