import request from '@/utils/request'

/** GET /api/lottery/issue/current */
export function getCurrentIssue(lotteryType = 'SSQ') {
  return request.get('/lottery/issue/current', { params: { lotteryType } })
}

/** POST /api/lottery/bet */
export function placeBet(data) {
  return request.post('/lottery/bet', data)
}

/** POST /api/lottery/chase */
export function placeChase(data) {
  return request.post('/lottery/chase', data)
}

/** POST /api/lottery/chase/cancel */
export function cancelChase(data) {
  return request.post('/lottery/chase/cancel', data)
}

/** GET /api/lottery/order/list */
export function listOrders(params) {
  return request.get('/lottery/order/list', { params })
}

/** GET /api/lottery/order/detail/{orderNo} */
export function getOrderDetail(orderNo) {
  return request.get(`/lottery/order/detail/${orderNo}`)
}

/**
 * 包号批量投注：循环调用单注接口，每注独立幂等键
 * @returns {{ total, success, failed, orderNos }}
 */
export async function placeBatchBet({ lotteryType, issueNo, betNumbersList, multiple, batchId }) {
  const orderNos = []
  let success = 0
  let failed = 0
  const list = betNumbersList || []
  for (let i = 0; i < list.length; i++) {
    const betNumbers = list[i]
    const idempotentKey = `pkg_${batchId}_${i}_${betNumbers.replace(/[|,]/g, '')}`
    try {
      const res = await placeBet({
        lotteryType,
        issueNo,
        betNumbers,
        betCount: 1,
        multiple,
        idempotentKey,
      })
      orderNos.push(res.data?.data?.orderNo || res.data?.orderNo)
      success += 1
    } catch {
      failed += 1
    }
  }
  return { total: list.length, success, failed, orderNos }
}
