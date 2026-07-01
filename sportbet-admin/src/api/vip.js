import request from '@/utils/request'

export function listVipLevels() {
  return request.get('/admin/vip/level/list')
}

export function saveVipLevel(data) {
  return request.post('/admin/vip/level/save', data)
}

export function deleteVipLevel(id) {
  return request.delete(`/admin/vip/level/${id}`)
}

export function listVipGrowthConfigs() {
  return request.get('/admin/vip/growth/config/list')
}

export function saveVipGrowthConfig(data) {
  return request.post('/admin/vip/growth/config/save', data)
}

export function listVipRewards(params) {
  return request.get('/admin/vip/reward/list', { params })
}

export function issueVipReward(id) {
  return request.post(`/admin/vip/reward/${id}/issue`)
}

export function rejectVipReward(id, remark) {
  return request.post(`/admin/vip/reward/${id}/reject`, { remark })
}

export function listVipRisks(params) {
  return request.get('/admin/vip/risk/list', { params })
}

export function reviewVipRisk(id, approved, remark) {
  return request.post(`/admin/vip/risk/${id}/review`, { approved, remark })
}
