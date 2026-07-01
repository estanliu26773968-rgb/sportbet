/**
 * Fake Payment Gateway 渠道密钥映射（与 deploy/mysql/init/01-init-db.sql 种子数据一致）
 * 仅用于 /pay/mock 页面模拟第三方支付网关签名，不代表生产配置。
 */
export const MOCK_GATEWAY_CHANNEL_SECRETS = {
  ALIPAY: {
    merchantNo: 'MCH_ALIPAY',
    apiKey: 'sportbet-alipay-secret-key',
  },
  WECHAT: {
    merchantNo: 'MCH_WECHAT',
    apiKey: 'sportbet-wechat-secret-key',
  },
  BANK: {
    merchantNo: 'MCH_BANK',
    apiKey: 'sportbet-bank-secret-key',
  },
  LOCAL: {
    merchantNo: 'MCH_LOCAL',
    apiKey: 'sportbet-local-secret-key',
  },
}

export const PAYMENT_UI_STATUS = {
  WAITING: 'WAITING',
  PROCESSING: 'PROCESSING',
  SUCCESS: 'SUCCESS',
  FAILED: 'FAILED',
}

export const PAYMENT_UI_STATUS_LABELS = {
  WAITING: 'Waiting',
  PROCESSING: 'Processing',
  SUCCESS: 'Success',
  FAILED: 'Failed',
}

export const PAYMENT_CHANNEL_ICONS = {
  BANK: { label: '银行卡', icon: 'bank-card' },
  ALIPAY: { label: '支付宝', icon: 'wallet' },
  WECHAT: { label: '微信', icon: 'chat-dot-round' },
  USDT: { label: 'USDT', icon: 'coin' },
}

/**
 * @param {string} channelCode
 */
export function getMockGatewaySecrets(channelCode) {
  if (!channelCode) {
    return null
  }
  return MOCK_GATEWAY_CHANNEL_SECRETS[channelCode.toUpperCase()] || null
}
