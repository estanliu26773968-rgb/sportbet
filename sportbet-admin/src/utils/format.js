import dayjs from 'dayjs'

export function formatMoney(value, currency = 'CNY') {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  const num = Number(value)
  if (Number.isNaN(num)) {
    return '—'
  }
  const formatted = num.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
  if (currency === 'CNY') {
    return `¥${formatted}`
  }
  if (currency === 'USDT') {
    return `${formatted} USDT`
  }
  return `${formatted} ${currency}`
}

export function formatDateTime(value) {
  if (!value) {
    return '—'
  }
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

export function formatDate(value) {
  if (!value) {
    return '—'
  }
  return dayjs(value).format('YYYY-MM-DD')
}
