/** 与后端 PaymentChannelType 枚举一致 */
const CHANNEL_TYPE_LABELS = {
  BANK: '银行卡',
  ALIPAY: '支付宝',
  WECHAT: '微信支付',
  LOCAL: '本地支付',
}

/** UTF-8 被误读为 Latin-1 时的典型乱码特征 */
export function looksLikeMojibake(text) {
  if (!text) return false
  return /[æçÃâ]/.test(text)
}

/**
 * 展示支付渠道名称（优先 API channelName，乱码时回退 channelType）
 * @param {{ channelName?: string, channelType?: string, channelCode?: string }} channel
 */
export function getChannelDisplayName(channel) {
  if (!channel) return '—'
  if (channel.channelName && !looksLikeMojibake(channel.channelName)) {
    return channel.channelName
  }
  return (
    CHANNEL_TYPE_LABELS[channel.channelType]
    || CHANNEL_TYPE_LABELS[channel.channelCode]
    || channel.channelName
    || channel.channelCode
    || '—'
  )
}

export function getChannelLabel(channel) {
  const range = `${channel?.minAmount ?? 0} - ${channel?.maxAmount ?? '∞'}`
  return `${getChannelDisplayName(channel)} (${range})`
}
