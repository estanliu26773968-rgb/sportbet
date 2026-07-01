import { defineStore } from 'pinia'
import * as authApi from '@/api/auth'
import {
  clearAuth,
  getRefreshToken,
  getStoredUser,
  getToken,
  setRefreshToken,
  setStoredUser,
  setToken,
} from '@/utils/storage'
import { canWrite, isAdminRole } from '@/utils/permission'
import { usePermissionStore } from '@/stores/permission'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    refreshToken: getRefreshToken(),
    userInfo: getStoredUser(),
  }),

  getters: {
    isLogin: (state) => Boolean(state.token),
    role: (state) => state.userInfo?.role ?? '',
    username: (state) => state.userInfo?.username ?? '',
    canWrite: (state) => canWrite(state.userInfo?.role),
  },

  actions: {
    setSession(loginData) {
      const { accessToken, refreshToken, userInfo } = loginData || {}
      this.token = accessToken || ''
      this.refreshToken = refreshToken || ''
      this.userInfo = userInfo || null
      setToken(this.token)
      setRefreshToken(this.refreshToken)
      setStoredUser(userInfo)
    },

    clearSession() {
      this.token = ''
      this.refreshToken = ''
      this.userInfo = null
      clearAuth()
      usePermissionStore().clear()
    },

    restoreFromStorage() {
      this.token = getToken()
      this.refreshToken = getRefreshToken()
      this.userInfo = getStoredUser()
    },

    async login(credentials) {
      const response = await authApi.login(credentials)
      const loginData = response.data.data
      if (!isAdminRole(loginData?.userInfo?.role)) {
        throw new Error('该账号无后台访问权限')
      }
      this.setSession(loginData)
      return loginData
    },

    async logout() {
      try {
        if (this.token) {
          await authApi.logout()
        }
      } finally {
        this.clearSession()
      }
    },

    logoutLocal() {
      this.clearSession()
    },
  },
})
