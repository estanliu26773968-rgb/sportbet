#!/usr/bin/env node
/**
 * Apply all pending DB init scripts to local MySQL.
 * Usage: node scripts/apply-migrations.mjs
 */
import { readdirSync, readFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const __dirname = dirname(fileURLToPath(import.meta.url))
const ROOT = resolve(__dirname, '..')
const INIT = resolve(ROOT, 'deploy/mysql/init')

const CFG = {
  host: process.env.MYSQL_HOST || '127.0.0.1',
  port: process.env.MYSQL_PORT || '3308',
  user: process.env.MYSQL_USER || 'sportbet',
  password: process.env.MYSQL_PASSWORD || 'sportbet123',
  database: process.env.MYSQL_DATABASE || 'sportbet',
}

const FILES = readdirSync(INIT)
  .filter((f) => f.endsWith('.sql'))
  .sort()

function runSqlFile(file) {
  const path = resolve(INIT, file)
  const sql = readFileSync(path, 'utf8')
  const r = spawnSync(
    'mysql',
    ['--default-character-set=utf8mb4', '-h', CFG.host, '-P', CFG.port, '-u', CFG.user, `-p${CFG.password}`, CFG.database],
    { input: sql, encoding: 'utf8', timeout: 180000 }
  )
  const err = (r.stderr || '').trim()
  const ignorable = /already exists|Duplicate column|Duplicate key name|Duplicate entry/i
  if (r.status !== 0 && !ignorable.test(err)) {
    console.error(`[FAIL] ${file}:`, err.slice(0, 300) || r.error?.message)
    return false
  }
  console.log(`[OK] ${file}${ignorable.test(err) ? ' (partial — seed skipped)' : ''}`)
  return true
}

console.log(`Applying ${FILES.length} migrations to ${CFG.host}:${CFG.port}/${CFG.database}\n`)
let ok = true
for (const f of FILES) {
  if (!runSqlFile(f)) ok = false
}
process.exit(ok ? 0 : 1)
