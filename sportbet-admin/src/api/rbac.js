import request from '@/utils/request'

export function getRbacContext() {
  return request.get('/admin/rbac/context')
}

export function listRoles() {
  return request.get('/admin/rbac/role/list')
}

export function saveRole(data) {
  return request.post('/admin/rbac/role/save', data)
}

export function deleteRole(id) {
  return request.delete(`/admin/rbac/role/${id}`)
}

export function getPermissionTree() {
  return request.get('/admin/rbac/permission/tree')
}

export function savePermission(data) {
  return request.post('/admin/rbac/permission/save', data)
}

export function deletePermission(id) {
  return request.delete(`/admin/rbac/permission/${id}`)
}

export function listDataScopes(roleId) {
  return request.get('/admin/rbac/data-scope/list', { params: { roleId } })
}

export function saveDataScope(data) {
  return request.post('/admin/rbac/data-scope/save', data)
}

export function getUserRoles(userId) {
  return request.get(`/admin/rbac/user/${userId}/roles`)
}

export function assignUserRoles(data) {
  return request.post('/admin/rbac/user/assign', data)
}
