/**
 * 第三方支付回调 HMAC-SHA256 签名（与后端 PaymentSignUtil 一致）
 */

function plainAmount(value) {
  const text = String(value)
  if (text.includes('.')) {
    return text.replace(/0+$/, '').replace(/\.$/, '') || '0'
  }
  return text || '0'
}

async function hmacSha256(apiKey, content) {
  const encoder = new TextEncoder()
  const key = await crypto.subtle.importKey(
    'raw',
    encoder.encode(apiKey),
    { name: 'HMAC', hash: 'SHA-256' },
    false,
    ['sign'],
  )
  const signature = await crypto.subtle.sign('HMAC', key, encoder.encode(content))
  return Array.from(new Uint8Array(signature))
    .map((byte) => byte.toString(16).padStart(2, '0'))
    .join('')
}

function buildSignContent(merchantNo, orderNo, thirdOrderNo, amount, status, timestamp) {
  const amt = plainAmount(amount)
  return `amount=${amt}&merchantNo=${merchantNo}&orderNo=${orderNo}&status=${status}&thirdOrderNo=${thirdOrderNo}&timestamp=${timestamp}`
}

/**
 * @param {object} params
 * @param {string} params.apiKey
 * @param {string} params.merchantNo
 * @param {string} params.orderNo
 * @param {string} params.thirdOrderNo
 * @param {number|string} params.amount
 * @param {'SUCCESS'|'FAIL'} [params.status]
 */
export async function buildPaymentCallbackBody({
  apiKey,
  merchantNo,
  orderNo,
  thirdOrderNo,
  amount,
  status = 'SUCCESS',
}) {
  const timestamp = String(Date.now())
  const amt = plainAmount(amount)
  const content = buildSignContent(merchantNo, orderNo, thirdOrderNo, amt, status, timestamp)
  const sign = await hmacSha256(apiKey, content)

  return {
    merchantNo,
    orderNo,
    thirdOrderNo,
    amount: Number(amt),
    status,
    timestamp,
    sign,
  }
}
