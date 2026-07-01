import { usePermissionStore } from '@/stores/permission'
import { useUserStore } from '@/stores/user'
import { canWrite } from '@/utils/permission'

function checkPermission(el, binding) {
  const permStore = usePermissionStore()
  const userStore = useUserStore()
  const value = binding.value

  let allowed = true
  if (typeof value === 'string') {
    allowed = permStore.loaded ? permStore.hasPermission(value) : fallbackCheck(value, userStore.role)
  } else if (Array.isArray(value)) {
    allowed = permStore.loaded ? permStore.hasAnyPermission(value) : false
  }

  if (!allowed && el.parentNode) {
    el.parentNode.removeChild(el)
  }
}

function fallbackCheck(code, role) {
  if (code.endsWith(':edit') || code.endsWith(':issue') || code.endsWith(':send') || code.endsWith(':audit')) {
    return canWrite(role) || role === 'FINANCE'
  }
  return true
}

export function setupPermissionDirective(app) {
  app.directive('permission', {
    mounted: checkPermission,
    updated: checkPermission,
  })
}
