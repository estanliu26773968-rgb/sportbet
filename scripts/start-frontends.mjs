#!/usr/bin/env node
/**
 * Start Web (5173) + Admin (5174) + App H5 (5175) dev servers.
 * Usage: npm run dev:frontends
 */
import { spawn } from 'node:child_process'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const npm = process.platform === 'win32' ? 'npm.cmd' : 'npm'

const services = [
  { name: 'web', args: ['run', 'dev', '-w', 'sportbet-web'], url: 'http://127.0.0.1:3000' },
  { name: 'admin', args: ['run', 'dev', '-w', 'sportbet-admin'], url: 'http://127.0.0.1:3002' },
  { name: 'app-h5', args: ['run', 'dev:h5', '-w', 'sportbet-app'], url: 'http://127.0.0.1:3003' },
]

console.log('Starting SportBet frontends...\n')
for (const svc of services) {
  console.log(`  ${svc.name.padEnd(8)} → ${svc.url}`)
}

const children = services.map((svc) => {
  const child = spawn(npm, svc.args, { cwd: root, stdio: 'inherit', shell: process.platform === 'win32' })
  child.on('exit', (code) => {
    if (code) console.error(`[${svc.name}] exited with code ${code}`)
  })
  return child
})

function shutdown() {
  for (const child of children) child.kill('SIGTERM')
  process.exit(0)
}
process.on('SIGINT', shutdown)
process.on('SIGTERM', shutdown)
