import { defineStore } from 'pinia'
import { getRbacContext } from '@/api/rbac'

export const usePermissionStore = defineStore('permission', {
  state: () => ({
    permissions: [],
    menus: [],
    roleCodes: [],
    loaded: false,
  }),

  getters: {
    hasPermission: (state) => (code) => {
      if (!code) return true
      if (state.roleCodes.includes('SUPER_ADMIN')) return true
      return state.permissions.includes(code)
    },
    hasAnyPermission: (state) => (codes = []) => {
      if (state.roleCodes.includes('SUPER_ADMIN')) return true
      return codes.some((c) => state.permissions.includes(c))
    },
  },

  actions: {
    setFromUserInfo(userInfo) {
      this.permissions = userInfo?.permissions || []
      this.menus = userInfo?.menus || []
      this.roleCodes = userInfo?.roleCodes || (userInfo?.role ? [userInfo.role] : [])
      this.loaded = this.permissions.length > 0 || this.menus.length > 0
    },

    async loadContext() {
      const res = await getRbacContext()
      const ctx = res.data?.data ?? res.data
      this.permissions = ctx?.permissions || []
      this.menus = ctx?.menus || []
      this.roleCodes = ctx?.roleCodes || []
      this.loaded = true
      return ctx
    },

    clear() {
      this.permissions = []
      this.menus = []
      this.roleCodes = []
      this.loaded = false
    },
  },
})
