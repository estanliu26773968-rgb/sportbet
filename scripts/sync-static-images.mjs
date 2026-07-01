#!/usr/bin/env node
/**
 * Copy shared mock OSS images into each frontend public/images folder.
 * Usage: node scripts/sync-static-images.mjs
 */
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const source = path.join(root, 'packages', 'sportbet-shared', 'assets', 'images')
const targets = [
  path.join(root, 'sportbet-web', 'public', 'images'),
  path.join(root, 'sportbet-admin', 'public', 'images'),
  path.join(root, 'sportbet-app', 'public', 'images'),
]

function copyDir(src, dest) {
  fs.mkdirSync(dest, { recursive: true })
  for (const entry of fs.readdirSync(src, { withFileTypes: true })) {
    const from = path.join(src, entry.name)
    const to = path.join(dest, entry.name)
    if (entry.isDirectory()) {
      copyDir(from, to)
    } else {
      fs.copyFileSync(from, to)
    }
  }
}

if (!fs.existsSync(source)) {
  console.error(`Source not found: ${source}`)
  process.exit(1)
}

for (const target of targets) {
  copyDir(source, target)
  console.log(`Synced images -> ${target}`)
}

const tabDir = path.join(root, 'sportbet-app', 'static', 'tab')
fs.mkdirSync(tabDir, { recursive: true })

const tabInactive = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAAOklEQVR42u3OMQEAAAgDoNm/9CZ2Bk0AAAAAAElFTkSuQmCC',
  'base64',
)
const tabActive = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAAPklEQVR42u3OMQEAAAgDoNm/cZ2Bk0AAAAAA8K8B8nIAAV9l9k0AAAAASUVORK5CYII=',
  'base64',
)

const tabFiles = {
  'home.png': tabInactive,
  'home-active.png': tabActive,
  'sports.png': tabInactive,
  'sports-active.png': tabActive,
  'wallet.png': tabInactive,
  'wallet-active.png': tabActive,
  'profile.png': tabInactive,
  'profile-active.png': tabActive,
}

for (const [filename, content] of Object.entries(tabFiles)) {
  fs.writeFileSync(path.join(tabDir, filename), content)
}
console.log(`Synced tab icons -> ${tabDir}`)
