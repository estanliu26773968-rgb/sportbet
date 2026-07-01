import request from '../utils/request.js'

/**
 * GET /api/lobby/categories
 */
export function getCategories() {
  return request.get('/lobby/categories')
}

/**
 * GET /api/lobby/providers
 * @param {{ categoryCode?: string }} params
 */
export function getProviders(params = {}) {
  return request.get('/lobby/providers', { params })
}

/**
 * GET /api/lobby/recommend
 */
export function getRecommend() {
  return request.get('/lobby/recommend')
}
