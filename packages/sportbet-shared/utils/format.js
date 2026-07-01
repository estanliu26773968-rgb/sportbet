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
  return `${formatted} ${currency}`
}

export function formatDateTime(value) {
  if (!value) {
    return '—'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  })
}
