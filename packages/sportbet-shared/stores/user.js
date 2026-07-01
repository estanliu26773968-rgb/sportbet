import { defineStore } from 'pinia'
import * as authApi from '../api/auth.js'
import * as userApi from '../api/user.js'
import {
  clearAuth,
  getRefreshToken,
  getStoredUser,
  getToken,
  setRefreshToken,
  setStoredUser,
  setToken,
} from '../utils/storage.js'
import { getUserIdFromToken, normalizeUserId } from '../utils/userId.js'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    refreshToken: getRefreshToken(),
    userId: getStoredUser()?.userId ?? null,
    username: getStoredUser()?.username ?? '',
    userInfo: getStoredUser(),
    profile: null,
    profileLoading: false,
  }),

  getters: {
    isLogin: (state) => Boolean(state.token),
  },

  actions: {
    setSession(loginData) {
      const { accessToken, refreshToken, userInfo } = loginData || {}
      this.token = accessToken || ''
      this.refreshToken = refreshToken || ''
      this.userInfo = userInfo || null
      this.userId = normalizeUserId(userInfo?.userId) || getUserIdFromToken(this.token)
      this.username = userInfo?.username ?? ''

      setToken(this.token)
      setRefreshToken(this.refreshToken)
      setStoredUser({
        ...(userInfo || {}),
        userId: this.userId,
      })
    },

    clearSession() {
      this.token = ''
      this.refreshToken = ''
      this.userId = null
      this.username = ''
      this.userInfo = null
      this.profile = null
      clearAuth()
      import('./wallet.js').then(({ useWalletStore }) => {
        useWalletStore().clearBalance()
      })
      import('./odds.js').then(({ useOddsStore }) => {
        useOddsStore().clear()
      })
      import('../websocket/wsManager.js').then(({ getWsManager }) => {
        getWsManager().forceDisconnect()
      })
    },

    restoreFromStorage() {
      const user = getStoredUser()
      this.token = getToken()
      this.refreshToken = getRefreshToken()
      this.userInfo = user
      this.userId = normalizeUserId(user?.userId) || getUserIdFromToken(this.token)
      this.username = user?.username ?? ''
    },

    async login(credentials) {
      const response = await authApi.login(credentials)
      const loginData = response.data.data
      this.setSession(loginData)
      return loginData
    },

    async register(payload) {
      const response = await authApi.register(payload)
      return response.data.data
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

    syncFromApi(profile, info) {
      const merged = {
        ...(this.userInfo || {}),
        ...(info || {}),
        userId: normalizeUserId(profile?.userId ?? info?.userId ?? this.userId)
          || getUserIdFromToken(this.token),
        username: profile?.username ?? info?.username ?? this.username,
        nickname: profile?.nickname ?? info?.nickname,
        avatarUrl: profile?.avatarUrl ?? info?.avatarUrl,
        role: profile?.role ?? info?.role,
        phone: profile?.phone ?? info?.phone,
        email: profile?.email ?? info?.email,
        kycStatus: profile?.kycStatus ?? info?.kycStatus,
        inviteCode: info?.inviteCode ?? this.userInfo?.inviteCode,
      }
      this.profile = profile
      this.userInfo = merged
      this.userId = merged.userId ?? null
      this.username = merged.username ?? ''
      setStoredUser(merged)
      return merged
    },

    async fetchUserCenter() {
      this.profileLoading = true
      try {
        const [profileRes, infoRes] = await Promise.all([
          userApi.getProfile(),
          userApi.getUserInfo(),
        ])
        const profile = profileRes.data.data
        const info = infoRes.data.data
        this.syncFromApi(profile, info)
        return { profile, info }
      } finally {
        this.profileLoading = false
      }
    },
  },
})
