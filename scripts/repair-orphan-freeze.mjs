#!/usr/bin/env node
import { spawnSync } from 'node:child_process'

function q(sql) {
  const r = spawnSync('mysql', ['-h','127.0.0.1','-P','3308','-u','sportbet','-psportbet123','sportbet','-e',sql], { encoding:'utf8' })
  return (r.stdout || '') + (r.stderr || '')
}

console.log(q(`
  UPDATE wallet_account wa
  SET wa.frozen_balance = COALESCE((
      SELECT SUM(bo.total_stake) FROM bet_order bo
      WHERE bo.user_id = wa.user_id AND bo.status = 1
  ), 0),
  wa.available_balance = wa.available_balance + (wa.frozen_balance - COALESCE((
      SELECT SUM(bo.total_stake) FROM bet_order bo
      WHERE bo.user_id = wa.user_id AND bo.status = 1
  ), 0))
  WHERE wa.account_type='FIAT' AND wa.currency='CNY'
    AND wa.frozen_balance <> COALESCE((
      SELECT SUM(bo.total_stake) FROM bet_order bo
      WHERE bo.user_id = wa.user_id AND bo.status = 1
    ), 0);
`))

console.log(q(`DELETE FROM mq_consume_log WHERE status='FAILED'`))
console.log('Repair complete')
