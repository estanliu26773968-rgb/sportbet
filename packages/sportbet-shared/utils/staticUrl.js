const ABSOLUTE_URL_RE = /^https?:\/\//i
const DATA_URL_RE = /^data:/i
const BLOB_URL_RE = /^blob:/i

export const STATIC_DEFAULTS = {
  avatar: 'defaults/avatar.svg',
  gameThumb: 'defaults/game-thumb.svg',
  image: 'defaults/image.svg',
  logo: 'brand/logo.svg',
}

function readEnv(name, fallback = '') {
  return import.meta.env?.[name] ?? fallback
}

export function getStaticBaseUrl() {
  return readEnv('VITE_STATIC_BASE_URL', '')
}

export function getStaticVersion() {
  return readEnv('VITE_STATIC_VERSION', import.meta.env?.DEV ? 'dev' : '1.0.0')
}

function normalizePath(path) {
  return String(path).replace(/^\/+/, '')
}

function appendVersion(url, version) {
  if (!version) {
    return url
  }
  if (/[?&]v=/.test(url)) {
    return url
  }
  const encoded = encodeURIComponent(version)
  return url.includes('?') ? `${url}&v=${encoded}` : `${url}?v=${encoded}`
}

export function getStaticUrl(path, options = {}) {
  if (!path) {
    return ''
  }

  const value = String(path).trim()
  if (ABSOLUTE_URL_RE.test(value) || DATA_URL_RE.test(value) || BLOB_URL_RE.test(value)) {
    return appendVersion(value, options.version ?? getStaticVersion())
  }

  const normalized = normalizePath(value)
  const base = options.baseUrl ?? getStaticBaseUrl()
  const version = options.version ?? getStaticVersion()
  const url = base
    ? `${base.replace(/\/$/, '')}/${normalized}`
    : `/images/${normalized}`

  return appendVersion(url, version)
}

export function resolveImageUrl(source, options = {}) {
  if (!source) {
    return ''
  }

  const value = String(source).trim()
  if (ABSOLUTE_URL_RE.test(value) || DATA_URL_RE.test(value) || BLOB_URL_RE.test(value)) {
    return value
  }

  if (value.startsWith('/api/') || value.startsWith('/uploads/') || value.startsWith('/third/')) {
    return value
  }

  if (value.startsWith('/images/')) {
    return appendVersion(value, options.version ?? getStaticVersion())
  }

  return getStaticUrl(value, options)
}

export function getDefaultStaticUrl(key = 'image', options = {}) {
  const path = STATIC_DEFAULTS[key] || STATIC_DEFAULTS.image
  return getStaticUrl(path, options)
}

export function handleStaticImageError(event, fallbackKey = 'image') {
  const target = event?.target
  if (!target || target.dataset?.staticFallbackApplied === 'true') {
    return
  }

  target.dataset.staticFallbackApplied = 'true'
  target.src = getDefaultStaticUrl(fallbackKey)
}
