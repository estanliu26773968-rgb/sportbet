import axios from 'axios'
import { ElMessage } from 'element-plus'

/** Dev/test simulator — no JWT (proxied to /third/sportsbook/simulator). */
const simulator = axios.create({
  baseURL: '/third/sportsbook/simulator/match',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
})

simulator.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload && typeof payload.code === 'number' && payload.code !== 0) {
      ElMessage.error(payload.message || '模拟器请求失败')
      return Promise.reject(payload)
    }
    return response
  },
  (error) => {
    const msg = error.response?.data?.message || error.message || '模拟器请求失败'
    ElMessage.error(msg)
    return Promise.reject(error)
  },
)

function unwrap(response) {
  return response.data.data
}

export function getSimulatorState(matchId) {
  return simulator.get(`/${matchId}/state`).then(unwrap)
}

export function resetMatch(matchId) {
  return simulator.post(`/${matchId}/reset`, {}).then(unwrap)
}

export function kickoffMatch(matchId, homeScore = 0, awayScore = 0) {
  return simulator.post(`/${matchId}/kickoff`, { homeScore, awayScore }).then(unwrap)
}

export function finishMatch(matchId, homeScore, awayScore, status = 'FINISHED') {
  return simulator.post(`/${matchId}/finish`, { homeScore, awayScore, status }).then(unwrap)
}
