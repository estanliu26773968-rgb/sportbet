export const SYSTEM_CONFIG_KEY = {
  USDT_CHAIN: 'USDT_CHAIN',
  ODDS: 'ODDS',
  LIMIT: 'LIMIT',
  REBATE: 'REBATE',
  AGENT_COMMISSION: 'AGENT_COMMISSION',
}

export const PAYMENT_CHANNEL_TYPE_OPTIONS = [
  { label: '银行卡', value: 'BANK' },
  { label: '支付宝', value: 'ALIPAY' },
  { label: '微信支付', value: 'WECHAT' },
  { label: '本地支付', value: 'LOCAL' },
]

export const PAYMENT_CHANNEL_STATUS_OPTIONS = [
  { label: '启用', value: 1 },
  { label: '禁用', value: 0 },
]

export const PAYMENT_DIRECTION_OPTIONS = [
  { label: '入款', value: 'IN' },
  { label: '出款', value: 'OUT' },
  { label: '双向', value: 'BOTH' },
]

export const AGENT_SETTLE_CYCLE_OPTIONS = [
  { label: '日结', value: 'DAILY' },
  { label: '周结', value: 'WEEKLY' },
  { label: '月结', value: 'MONTHLY' },
]

export function createPaymentChannelForm() {
  return {
    channelId: null,
    channelCode: '',
    channelName: '',
    channelType: 'BANK',
    direction: 'IN',
    merchantId: '',
    apiKey: '',
    callbackUrl: '',
    settlementType: 'T0',
    feeRate: '0',
    minAmount: '',
    maxAmount: '',
    status: 1,
    enabled: true,
    sortOrder: 0,
    remark: '',
  }
}
