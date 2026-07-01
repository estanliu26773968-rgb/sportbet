const MOCK_PAY_PATH = '/pay/mock'
const DEV_MOCK_HOST = 'mock-pay.sportbet.com'

/**
 * 开发环境且 payUrl 指向 mock 收银台时走本地 /pay/mock 路由（避免跳转到错误端口）
 * @param {string} payUrl
 */
export function isDevMockPayUrl(payUrl) {
  if (!payUrl || !import.meta.env.DEV) {
    return false
  }
  if (payUrl.includes(DEV_MOCK_HOST)) {
    return true
  }
  try {
    const url = new URL(payUrl, window.location.origin)
    const isLocalHost = url.hostname === 'localhost' || url.hostname === '127.0.0.1'
    return isLocalHost && url.pathname.startsWith('/pay/mock')
  } catch {
    return false
  }
}

/**
 * @param {Record<string, string|number|undefined|null>} query
 */
export function buildMockPayRoute(query = {}) {
  const params = new URLSearchParams()
  const orderNo = query.orderNo
  const channel = query.channel || query.channelCode
  const amount = query.amount
  const channelOrderNo = query.channelOrderNo
  const payUrl = query.payUrl

  if (orderNo) params.set('orderNo', String(orderNo))
  if (channelOrderNo) params.set('channelOrderNo', String(channelOrderNo))
  if (amount != null && amount !== '') params.set('amount', String(amount))
  if (channel) params.set('channel', String(channel))
  if (payUrl) params.set('payUrl', String(payUrl))
  if (query.expireAt) params.set('expireAt', String(query.expireAt))

  const qs = params.toString()
  return qs ? `${MOCK_PAY_PATH}?${qs}` : MOCK_PAY_PATH
}

/**
 * 从 payUrl 与充值上下文构建 /pay/mock 路由
 * @param {string} payUrl
 * @param {{ orderNo?: string, channelOrderNo?: string, amount?: number|string, channelCode?: string, channel?: string, expireAt?: string }} context
 */
export function resolveDevMockPayRoute(payUrl, context = {}) {
  let parsed = null
  try {
    parsed = new URL(payUrl, window.location.origin)
  } catch {
    parsed = null
  }

  return buildMockPayRoute({
    orderNo: context.orderNo || parsed?.searchParams.get('orderNo') || undefined,
    channelOrderNo: context.channelOrderNo || parsed?.searchParams.get('channelOrderNo') || undefined,
    amount: context.amount ?? parsed?.searchParams.get('amount') ?? undefined,
    channel: context.channelCode
      || context.channel
      || parsed?.searchParams.get('channel')
      || parsed?.searchParams.get('channelCode')
      || undefined,
    payUrl,
    expireAt: context.expireAt,
  })
}

/**
 * @deprecated 使用 isDevMockPayUrl
 */
export function isInternalPayUrl(payUrl) {
  return isDevMockPayUrl(payUrl)
}

/**
 * 充值成功后跳转支付页
 * 开发环境 + mock-pay.sportbet.com → router /pay/mock
 * 其它情况 → window.location.href = payUrl（生产真实第三方）
 * @param {import('vue-router').Router} router
 * @param {{ payUrl?: string, orderNo?: string, channelOrderNo?: string, amount?: number }} rechargeResult
 * @param {{ amount?: number, channelCode?: string }} [context]
 */
export function navigateToPayment(router, rechargeResult, context = {}) {
  const payUrl = rechargeResult?.payUrl
  if (!payUrl) {
    return false
  }

  if (isDevMockPayUrl(payUrl)) {
    const target = resolveDevMockPayRoute(payUrl, {
      orderNo: rechargeResult.orderNo,
      channelOrderNo: rechargeResult.channelOrderNo,
      amount: context.amount ?? rechargeResult.amount,
      channelCode: context.channelCode,
      expireAt: rechargeResult.expireAt,
      payUrl,
    })
    router.push(target)
    return true
  }

  window.location.href = payUrl
  return true
}
