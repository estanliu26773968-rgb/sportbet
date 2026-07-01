import axios from 'axios'
import { getPlatform } from '../platform/index.js'
import { getToken } from './storage.js'

const AUTH_WHITELIST = ['/auth/login', '/auth/register']

let unauthorizedHandler = null

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

const request = axios.create({
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

function resolveBaseUrl() {
  return getPlatform().getApiBaseUrl()
}

function logRequest(config) {
  if (!getPlatform().isDev()) {
    return
  }
  console.info(`[API] → ${config.method?.toUpperCase()} ${config.baseURL}${config.url}`, config.data ?? '')
}

function logResponse(response) {
  if (!getPlatform().isDev()) {
    return
  }
  console.info(`[API] ← ${response.config.method?.toUpperCase()} ${response.config.url}`, response.data)
}

function logError(error) {
  if (!getPlatform().isDev()) {
    return
  }
  console.error('[API] ✕', error)
}

function isAuthWhitelisted(url = '') {
  return AUTH_WHITELIST.some((path) => url.includes(path))
}

async function handleUnauthorized() {
  if (unauthorizedHandler) {
    await unauthorizedHandler()
    return
  }
  getPlatform().toast('登录已过期，请重新登录')
  getPlatform().navigateToLogin(getPlatform().getCurrentPath())
}

request.interceptors.request.use(
  (config) => {
    config.baseURL = config.baseURL || resolveBaseUrl()
    const token = getToken()
    if (token && !isAuthWhitelisted(config.url)) {
      config.headers.Authorization = `Bearer ${token}`
    }
    logRequest(config)
    return config
  },
  (error) => {
    logError(error)
    return Promise.reject(error)
  },
)

request.interceptors.response.use(
  (response) => {
    logResponse(response)
    const payload = response.data
    if (payload && typeof payload.code === 'number' && payload.code !== 0) {
      if (!response.config.silent) {
        getPlatform().toast(payload.message || '请求失败')
      }
      return Promise.reject(payload)
    }
    return response
  },
  (error) => {
    logError(error)
    const status = error.response?.status
    const payload = error.response?.data

    if (status === 401) {
      getPlatform().toast('登录已过期，请重新登录')
      handleUnauthorized()
      return Promise.reject(error)
    }

    if (status === 403) {
      if (!error.config?.silent) {
        getPlatform().toast(payload?.message || '无权限访问')
      }
      return Promise.reject(error)
    }

    if (!error.response) {
      const msg = error.code === 'ECONNABORTED'
        ? '请求超时，请稍后重试'
        : '无法连接服务器，请确认后端 API 已启动（8080）'
      if (!error.config?.silent) {
        getPlatform().toast(msg)
      }
      return Promise.reject(error)
    }

    if (status >= 500) {
      getPlatform().toast(payload?.message || '服务器繁忙，请稍后重试')
      return Promise.reject(error)
    }

    if (payload?.message) {
      getPlatform().toast(payload.message)
    } else if (error.message) {
      getPlatform().toast(error.message)
    }

    return Promise.reject(error)
  },
)

export function upload(url, formData, config = {}) {
  return request.post(url, formData, {
    ...config,
    headers: {
      'Content-Type': 'multipart/form-data',
      ...config.headers,
    },
  })
}

export default request
