import { useUserStore } from '@/stores/user'
import { getUserIdFromToken, normalizeUserId } from '@/utils/userId'
import { getStoredUser, setStoredUser } from '@/utils/storage'

const PUBLIC_PATHS = ['/login', '/register']

export function setupRouterGuards(router) {
  router.beforeEach((to) => {
    const userStore = useUserStore()

    if (PUBLIC_PATHS.includes(to.path)) {
      if (userStore.isLogin) {
        return { path: '/' }
      }
      return true
    }

    if (!userStore.isLogin) {
      return {
        path: '/login',
        query: { redirect: to.fullPath },
      }
    }

    const jwtUserId = getUserIdFromToken()
    if (jwtUserId && jwtUserId !== normalizeUserId(userStore.userId)) {
      userStore.userId = jwtUserId
      const stored = getStoredUser()
      if (stored) {
        setStoredUser({ ...stored, userId: jwtUserId })
      }
    }

    return true
  })
}
