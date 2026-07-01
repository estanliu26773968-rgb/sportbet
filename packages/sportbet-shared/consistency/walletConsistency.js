import {
  diffById,
  diffValues,
  formatDiffReport,
  normalizeMoney,
} from './diffUtils.js'
import { createConsistencyLogger } from './consistencyLog.js'

const log = createConsistencyLogger('walletConsistency')

function normalizeWallet(wallet = {}) {
  const fiat = wallet.fiat ?? wallet
  return {
    availableBalance: normalizeMoney(fiat.availableBalance),
    frozenBalance: normalizeMoney(fiat.frozenBalance),
    totalBalance: normalizeMoney(fiat.totalBalance),
    currency: fiat.currency ?? 'CNY',
    accountType: fiat.accountType ?? 'FIAT',
  }
}

function normalizeLedgerRecords(records = []) {
  return records.map((item) => ({
    ledgerNo: String(item.ledgerNo),
    bizType: item.bizType,
    bizOrderNo: item.bizOrderNo ? String(item.bizOrderNo) : null,
    direction: item.direction,
    amount: normalizeMoney(item.amount),
    createdAt: item.createdAt,
  }))
}

export function compareWalletSnapshots(left, right) {
  const walletDiffs = diffValues(normalizeWallet(left?.wallet ?? left), normalizeWallet(right?.wallet ?? right), '$.wallet')
  return {
    scope: 'wallet',
    passed: walletDiffs.length === 0,
    diffs: walletDiffs,
    report: formatDiffReport(walletDiffs, { title: 'Wallet Consistency' }),
  }
}

export function compareLedgerSnapshots(left, right, { topN = 20 } = {}) {
  const leftRecords = normalizeLedgerRecords((left?.ledger?.records ?? left?.records ?? []).slice(0, topN))
  const rightRecords = normalizeLedgerRecords((right?.ledger?.records ?? right?.records ?? []).slice(0, topN))
  const diffs = diffById(leftRecords, rightRecords, 'ledgerNo', '$.ledger.records')
  return {
    scope: 'ledger',
    passed: diffs.length === 0,
    diffs,
    report: formatDiffReport(diffs, { title: 'Ledger Consistency' }),
  }
}

export function assertWalletEqual(left, right, label = 'wallet') {
  const result = compareWalletSnapshots(left, right)
  if (!result.passed) {
    log.error(`${label} mismatch`, { diffs: result.diffs })
    throw new Error(result.report)
  }
  log.info(`${label} matched`)
  return true
}

export function assertLedgerEqual(left, right, label = 'ledger') {
  const result = compareLedgerSnapshots(left, right)
  if (!result.passed) {
    log.error(`${label} mismatch`, { diffs: result.diffs })
    throw new Error(result.report)
  }
  log.info(`${label} matched`)
  return true
}

export { log as walletConsistencyLog }
