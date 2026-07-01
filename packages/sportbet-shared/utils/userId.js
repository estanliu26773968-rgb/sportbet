import { getToken } from '../utils/storage.js'

/**
 * 雪花 ID 超过 JS Number.MAX_SAFE_INTEGER，必须以字符串保存/传输。
 * @param {unknown} value
 * @returns {string|null}
 */
export function normalizeUserId(value) {
  if (value === null || value === undefined || value === '') {
    return null
  }
  return String(value)
}

/**
 * 从 JWT subject 读取 userId（字符串，无精度丢失）
 * @returns {string|null}
 */
export function getUserIdFromToken(token = getToken()) {
  if (!token) {
    return null
  }
  try {
    const payloadPart = token.split('.')[1]
    if (!payloadPart) {
      return null
    }
    const payload = JSON.parse(atob(payloadPart.replace(/-/g, '+').replace(/_/g, '/')))
    return normalizeUserId(payload.sub)
  } catch {
    return null
  }
}

/**
 * 解析当前用户 ID：优先 JWT subject（雪花 ID 字符串，无精度丢失）
 * @param {string|number|null|undefined} storeUserId
 */
export function resolveUserId(storeUserId) {
  const fromJwt = getUserIdFromToken()
  if (fromJwt) {
    return fromJwt
  }
  return normalizeUserId(storeUserId)
}
