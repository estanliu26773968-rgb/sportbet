/** 资金审计账变分类，与后端 FUND_BIZ_CATEGORIES 一致 */
export const FUND_BIZ_CATEGORY_OPTIONS = [
  { value: 'RECHARGE', label: '充值' },
  { value: 'WITHDRAW', label: '提款' },
  { value: 'SPORT', label: '体育投注' },
  { value: 'LOTTERY', label: '彩票投注' },
  { value: 'CASINO', label: '真人投注' },
  { value: 'SLOT', label: '老虎机投注' },
  { value: 'PAYOUT', label: '派奖' },
  { value: 'ACTIVITY', label: '活动奖励' },
  { value: 'AGENT', label: '代理佣金' },
]

export const FUND_EXPORT_TYPE = {
  OVERVIEW: 'OVERVIEW',
  LEDGER: 'LEDGER',
  RECONCILE: 'RECONCILE',
}

export const FUND_EXPORT_TYPE_OPTIONS = [
  { value: FUND_EXPORT_TYPE.OVERVIEW, label: '用户资金总览' },
  { value: FUND_EXPORT_TYPE.LEDGER, label: '账变流水' },
  { value: FUND_EXPORT_TYPE.RECONCILE, label: '对账结果' },
]

export function downloadBlob(blob, filename) {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

export function buildFundLedgerParams(query, timeRange) {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.userId) params.userId = Number(query.userId)
  if (query.bizCategory) params.bizCategory = query.bizCategory
  if (query.bizOrderNo) params.bizOrderNo = query.bizOrderNo.trim()
  if (timeRange?.[0]) params.startTime = timeRange[0]
  if (timeRange?.[1]) params.endTime = timeRange[1]
  return params
}
