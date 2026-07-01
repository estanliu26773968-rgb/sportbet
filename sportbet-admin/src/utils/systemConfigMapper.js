const CHAIN_KEYS = ['trc20', 'erc20', 'bep20']

function createUsdtChainBlock() {
  return {
    depositEnabled: true,
    withdrawEnabled: true,
    minDeposit: 10,
    minWithdraw: 100,
    confirmations: 19,
    fee: 1,
  }
}

export function createUsdtChainForm() {
  return {
    trc20: createUsdtChainBlock(),
    erc20: createUsdtChainBlock(),
    bep20: createUsdtChainBlock(),
  }
}

function parseChainBlock(raw, legacyPrefix, legacyRoot) {
  const block = createUsdtChainBlock()
  const source = raw && typeof raw === 'object' ? raw : legacyRoot
  if (raw && typeof raw === 'object') {
    block.depositEnabled = raw.depositEnabled !== false
    block.withdrawEnabled = raw.withdrawEnabled !== false
    block.minDeposit = Number(raw.minDeposit ?? block.minDeposit)
    block.minWithdraw = Number(raw.minWithdraw ?? block.minWithdraw)
    block.confirmations = Number(raw.confirmations ?? block.confirmations)
    block.fee = Number(raw.fee ?? block.fee)
    return block
  }
  if (source && legacyPrefix === 'trc20') {
    block.confirmations = Number(source.trc20Confirmations ?? block.confirmations)
    block.fee = Number(source.withdrawFeeTrc20 ?? block.fee)
  } else if (source && legacyPrefix === 'erc20') {
    block.confirmations = Number(source.erc20Confirmations ?? block.confirmations)
    block.fee = Number(source.withdrawFeeErc20 ?? block.fee)
  } else if (source && legacyPrefix === 'bep20') {
    block.confirmations = Number(source.bep20Confirmations ?? block.confirmations)
    block.fee = Number(source.withdrawFeeBep20 ?? block.fee)
  }
  return block
}

export function parseUsdtChainJson(configJson) {
  const raw = parseJsonObject(configJson)
  return {
    trc20: parseChainBlock(raw.trc20, 'trc20', raw),
    erc20: parseChainBlock(raw.erc20, 'erc20', raw),
    bep20: parseChainBlock(raw.bep20, 'bep20', raw),
  }
}

export function buildUsdtChainJson(form) {
  const result = {}
  CHAIN_KEYS.forEach((key) => {
    const block = form[key]
    result[key] = {
      depositEnabled: !!block.depositEnabled,
      withdrawEnabled: !!block.withdrawEnabled,
      minDeposit: Number(block.minDeposit),
      minWithdraw: Number(block.minWithdraw),
      confirmations: Number(block.confirmations),
      fee: Number(block.fee),
    }
  })
  return result
}

export function createOddsForm() {
  return {
    footballRate: 1.0,
    basketballRate: 1.0,
    liveRate: 0.95,
    maxOdds: 100,
    minOdds: 1.01,
    refreshSeconds: 3,
  }
}

export function parseOddsJson(configJson) {
  const raw = parseJsonObject(configJson)
  const defaults = createOddsForm()
  return {
    footballRate: Number(raw.footballRate ?? defaults.footballRate),
    basketballRate: Number(raw.basketballRate ?? defaults.basketballRate),
    liveRate: Number(raw.liveRate ?? defaults.liveRate),
    maxOdds: Number(raw.maxOdds ?? defaults.maxOdds),
    minOdds: Number(raw.minOdds ?? defaults.minOdds),
    refreshSeconds: Number(raw.refreshSeconds ?? defaults.refreshSeconds),
  }
}

export function buildOddsJson(form) {
  return {
    footballRate: Number(form.footballRate),
    basketballRate: Number(form.basketballRate),
    liveRate: Number(form.liveRate),
    maxOdds: Number(form.maxOdds),
    minOdds: Number(form.minOdds),
    refreshSeconds: Number(form.refreshSeconds),
  }
}

export function createLimitForm() {
  return {
    sportMinBet: 10,
    sportMaxBet: 10000,
    liveMinBet: 10,
    liveMaxBet: 5000,
    userMatchMaxBet: 50000,
    userDailyMaxBet: 100000,
  }
}

export function parseLimitJson(configJson) {
  const raw = parseJsonObject(configJson)
  const defaults = createLimitForm()
  return {
    sportMinBet: Number(raw.sportMinBet ?? raw.minStake ?? defaults.sportMinBet),
    sportMaxBet: Number(raw.sportMaxBet ?? raw.maxStake ?? defaults.sportMaxBet),
    liveMinBet: Number(raw.liveMinBet ?? defaults.liveMinBet),
    liveMaxBet: Number(raw.liveMaxBet ?? defaults.liveMaxBet),
    userMatchMaxBet: Number(raw.userMatchMaxBet ?? defaults.userMatchMaxBet),
    userDailyMaxBet: Number(raw.userDailyMaxBet ?? defaults.userDailyMaxBet),
  }
}

export function buildLimitJson(form) {
  return {
    sportMinBet: Number(form.sportMinBet),
    sportMaxBet: Number(form.sportMaxBet),
    liveMinBet: Number(form.liveMinBet),
    liveMaxBet: Number(form.liveMaxBet),
    userMatchMaxBet: Number(form.userMatchMaxBet),
    userDailyMaxBet: Number(form.userDailyMaxBet),
  }
}

export function createRebateForm() {
  return {
    sportRebatePercent: 0.5,
    casinoRebatePercent: 0.8,
    slotRebatePercent: 1.0,
    lotteryRebatePercent: 0.3,
    enabled: true,
  }
}

function rateToPercent(rate) {
  const num = Number(rate)
  if (Number.isNaN(num)) return 0
  return num <= 1 ? Number((num * 100).toFixed(4)) : num
}

export function parseRebateJson(configJson) {
  const raw = parseJsonObject(configJson)
  const defaults = createRebateForm()
  return {
    sportRebatePercent: rateToPercent(raw.sportRebatePercent ?? raw.sportRebateRate ?? defaults.sportRebatePercent),
    casinoRebatePercent: rateToPercent(raw.casinoRebatePercent ?? raw.casinoRebateRate ?? defaults.casinoRebatePercent),
    slotRebatePercent: rateToPercent(raw.slotRebatePercent ?? raw.slotRebateRate ?? defaults.slotRebatePercent),
    lotteryRebatePercent: rateToPercent(raw.lotteryRebatePercent ?? raw.lotteryRebateRate ?? defaults.lotteryRebatePercent),
    enabled: raw.enabled !== false,
  }
}

export function buildRebateJson(form) {
  return {
    sportRebatePercent: Number(form.sportRebatePercent),
    casinoRebatePercent: Number(form.casinoRebatePercent),
    slotRebatePercent: Number(form.slotRebatePercent),
    lotteryRebatePercent: Number(form.lotteryRebatePercent),
    enabled: !!form.enabled,
  }
}

export function createAgentCommissionForm() {
  return {
    l1CommissionPercent: 30,
    l2CommissionPercent: 10,
    settleCycle: 'DAILY',
    minSettleAmount: 100,
  }
}

function rateToCommissionPercent(rate) {
  const num = Number(rate)
  if (Number.isNaN(num)) return 0
  return num <= 1 ? Number((num * 100).toFixed(2)) : num
}

export function parseAgentCommissionJson(configJson) {
  const raw = parseJsonObject(configJson)
  const defaults = createAgentCommissionForm()
  let settleCycle = raw.settleCycle
  if (!settleCycle) {
    settleCycle = raw.commissionSettleImmediate === true ? 'DAILY' : 'WEEKLY'
  }
  return {
    l1CommissionPercent: rateToCommissionPercent(raw.l1CommissionPercent ?? raw.defaultL1Rate ?? defaults.l1CommissionPercent),
    l2CommissionPercent: rateToCommissionPercent(raw.l2CommissionPercent ?? raw.defaultL2Rate ?? defaults.l2CommissionPercent),
    settleCycle: settleCycle || defaults.settleCycle,
    minSettleAmount: Number(raw.minSettleAmount ?? defaults.minSettleAmount),
  }
}

export function buildAgentCommissionJson(form) {
  return {
    l1CommissionPercent: Number(form.l1CommissionPercent),
    l2CommissionPercent: Number(form.l2CommissionPercent),
    settleCycle: form.settleCycle,
    minSettleAmount: Number(form.minSettleAmount),
  }
}

export function parsePaymentChannelExtra(configJson) {
  const raw = parseJsonObject(configJson)
  return {
    sortOrder: Number(raw.sortOrder ?? 0),
    remark: raw.remark ?? '',
  }
}

export function buildPaymentChannelExtra(sortOrder, remark) {
  return {
    sortOrder: Number(sortOrder ?? 0),
    remark: remark ?? '',
  }
}

function parseJsonObject(configJson) {
  if (!configJson) return {}
  if (typeof configJson === 'object') return configJson
  try {
    return JSON.parse(configJson)
  } catch {
    return {}
  }
}
