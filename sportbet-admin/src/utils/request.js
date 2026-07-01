import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { getToken } from '@/utils/storage'

const AUTH_WHITELIST = ['/auth/login']

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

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
    return config
  },
  (error) => Promise.reject(error),
)

request.interceptors.response.use(
  (response) => {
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

export default request
