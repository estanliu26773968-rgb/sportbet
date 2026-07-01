import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'
import { isAdminRole } from '@/utils/permission'

export function setupRouterGuards(router) {
  router.beforeEach((to) => {
    const userStore = useUserStore()

    if (to.meta.public) {
      if (userStore.isLogin && isAdminRole(userStore.role)) {
        return { path: '/member' }
      }
      return true
    }

    if (!userStore.isLogin) {
      return {
        path: '/login',
        query: { redirect: to.fullPath },
      }
    }

    if (!isAdminRole(userStore.role)) {
      userStore.logoutLocal()
      return { path: '/login', query: { reason: 'forbidden' } }
    }

    const permStore = usePermissionStore()
    if (to.meta.permission && permStore.loaded) {
      if (!permStore.hasPermission(to.meta.permission)) {
        return { path: '/member' }
      }
    }

    return true
  })

  router.afterEach((to) => {
    const title = to.meta.title ? `${to.meta.title} - SportBet 运营后台` : 'SportBet 运营后台'
    document.title = title
  })
}
