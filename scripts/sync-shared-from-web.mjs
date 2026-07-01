import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const webSrc = path.join(root, 'sportbet-web', 'src')
const shared = path.join(root, 'packages', 'sportbet-shared')

const copies = [
  ['stores/odds.js', 'stores/odds.js'],
  ['utils/format.js', 'utils/format.js'],
  ['utils/userId.js', 'utils/userId.js'],
  ['utils/withdrawLabels.js', 'utils/withdrawLabels.js'],
  ['websocket/wsClient.js', 'websocket/wsClient.js'],
  ['api/auth.js', 'api/auth.js'],
  ['api/user.js', 'api/user.js'],
  ['api/wallet.js', 'api/wallet.js'],
  ['api/sportsbook.js', 'api/sportsbook.js'],
  ['api/payment.js', 'api/payment.js'],
  ['api/crypto.js', 'api/crypto.js'],
  ['api/withdraw.js', 'api/withdraw.js'],
  ['api/casino.js', 'api/casino.js'],
  ['api/slot.js', 'api/slot.js'],
  ['api/lottery.js', 'api/lottery.js'],
  ['api/activity.js', 'api/activity.js'],
  ['api/agent.js', 'api/agent.js'],
  ['api/matchSimulator.js', 'api/matchSimulator.js'],
]

const replacements = [
  ["from '@/utils/request'", "from '../utils/request.js'"],
  ['from "@/utils/request"', 'from "../utils/request.js"'],
  ["from '@/utils/storage'", "from '../utils/storage.js'"],
  ["from '@/utils/userId'", "from '../utils/userId.js'"],
  ["from '@/utils/withdrawLabels'", "from '../utils/withdrawLabels.js'"],
  ["from '@/api/auth'", "from '../api/auth.js'"],
  ["from '@/api/user'", "from '../api/user.js'"],
  ["from '@/api/wallet'", "from '../api/wallet.js'"],
  ["from '@/stores/user'", "from './user.js'"],
  ["from '@/stores/wallet'", "from './wallet.js'"],
  ["from '@/stores/odds'", "from './odds.js'"],
  ["from '@/websocket/wsClient'", "from '../websocket/wsClient.js'"],
  ["from '@/websocket/wsManager'", "from '../websocket/wsManager.js'"],
]

for (const [fromRel, toRel] of copies) {
  const from = path.join(webSrc, fromRel)
  const to = path.join(shared, toRel)
  let content = fs.readFileSync(from, 'utf8')
  for (const [a, b] of replacements) {
    content = content.split(a).join(b)
  }
  fs.writeFileSync(to, content, 'utf8')
  console.log('synced', toRel)
}

console.log('done')
