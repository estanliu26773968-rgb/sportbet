import { getPlatform } from '../platform/index.js'

const TOKEN_KEY = 'sportbet:access_token'
const REFRESH_TOKEN_KEY = 'sportbet:refresh_token'
const USER_KEY = 'sportbet:user'

function storage() {
  return getPlatform()
}

export function getToken() {
  return storage().getStorage(TOKEN_KEY)
}

export function setToken(token) {
  storage().setStorage(TOKEN_KEY, token)
}

export function getRefreshToken() {
  return storage().getStorage(REFRESH_TOKEN_KEY)
}

export function setRefreshToken(token) {
  storage().setStorage(REFRESH_TOKEN_KEY, token)
}

export function getStoredUser() {
  const raw = storage().getStorage(USER_KEY)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

export function setStoredUser(user) {
  if (user) {
    storage().setStorage(USER_KEY, JSON.stringify(user))
  } else {
    storage().removeStorage(USER_KEY)
  }
}

export function clearAuth() {
  storage().removeStorage(TOKEN_KEY)
  storage().removeStorage(REFRESH_TOKEN_KEY)
  storage().removeStorage(USER_KEY)
}
