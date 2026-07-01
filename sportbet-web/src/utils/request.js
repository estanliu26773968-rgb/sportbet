import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { getToken } from '@/utils/storage'

const AUTH_WHITELIST = ['/auth/login', '/auth/register']

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

function logRequest(config) {
  if (!import.meta.env.DEV) {
    return
  }
  console.info(`[API] → ${config.method?.toUpperCase()} ${config.baseURL}${config.url}`, config.data ?? '')
}

function logResponse(response) {
  if (!import.meta.env.DEV) {
    return
  }
  console.info(`[API] ← ${response.config.method?.toUpperCase()} ${response.config.url}`, response.data)
}

function logError(error) {
  if (!import.meta.env.DEV) {
    return
  }
  console.error('[API] ✕', error)
}

function isAuthWhitelisted(url = '') {
  return AUTH_WHITELIST.some((path) => url.includes(path))
}

async function handleUnauthorized() {
  const { useUserStore } = await import('@/stores/user')
  useUserStore().logoutLocal()
  if (router.currentRoute.value.path !== '/login') {
    router.push({
      path: '/login',
      query: { redirect: router.currentRoute.value.fullPath },
    })
  }
}

request.interceptors.request.use(
  (config) => {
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
        ElMessage.error(payload.message || '请求失败')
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
      ElMessage.error('登录已过期，请重新登录')
      handleUnauthorized()
      return Promise.reject(error)
    }

    if (status === 403) {
      if (!error.config?.silent) {
        ElMessage.error(payload?.message || '无权限访问')
      }
      return Promise.reject(error)
    }

    if (status >= 500) {
      ElMessage.error(payload?.message || '服务器繁忙，请稍后重试')
      return Promise.reject(error)
    }

    if (payload?.message) {
      ElMessage.error(payload.message)
    } else if (error.message) {
      ElMessage.error(error.message)
    }

    return Promise.reject(error)
  },
)

/**
 * Multipart upload helper.
 * @param {string} url relative path under baseURL
 * @param {FormData} formData
 * @param {import('axios').AxiosRequestConfig} [config]
 */
export function upload(url, formData, config = {}) {
  return request.post(url, formData, {
    ...config,
    headers: {
      'Content-Type': 'multipart/form-data',
      ...config.headers,
    },
  })
}

export function setupRequest(app) {
  app.config.globalProperties.$http = request
  app.provide('http', request)
}

export default request
