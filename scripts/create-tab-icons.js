const fs = require('node:fs')
const path = require('node:path')
const zlib = require('node:zlib')

function crc32(buf) {
  let crc = 0xffffffff
  for (let i = 0; i < buf.length; i += 1) {
    crc ^= buf[i]
    for (let j = 0; j < 8; j += 1) {
      crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0)
    }
  }
  return (crc ^ 0xffffffff) >>> 0
}

function chunk(type, data) {
  const typeBuf = Buffer.from(type)
  const len = Buffer.alloc(4)
  len.writeUInt32BE(data.length)
  const crcBuf = Buffer.alloc(4)
  crcBuf.writeUInt32BE(crc32(Buffer.concat([typeBuf, data])))
  return Buffer.concat([len, typeBuf, data, crcBuf])
}

function createSolidPng(size, rgba) {
  const [r, g, b, a] = rgba
  const raw = Buffer.alloc((size * size * 4) + size)
  let offset = 0
  for (let y = 0; y < size; y += 1) {
    raw[offset] = 0
    offset += 1
    for (let x = 0; x < size; x += 1) {
      raw[offset] = r
      raw[offset + 1] = g
      raw[offset + 2] = b
      raw[offset + 3] = a
      offset += 4
    }
  }
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(size, 0)
  ihdr.writeUInt32BE(size, 4)
  ihdr[8] = 8
  ihdr[9] = 6
  ihdr[10] = 0
  ihdr[11] = 0
  ihdr[12] = 0
  const idat = zlib.deflateSync(raw, { level: 9 })
  return Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    chunk('IHDR', ihdr),
    chunk('IDAT', idat),
    chunk('IEND', Buffer.alloc(0)),
  ])
}

const outDir = path.join(__dirname, '../sportbet-app/src/static/tab')
fs.mkdirSync(outDir, { recursive: true })

const icons = {
  'home.png': [139, 139, 158, 255],
  'home-active.png': [0, 230, 118, 255],
  'sports.png': [139, 139, 158, 255],
  'sports-active.png': [0, 230, 118, 255],
  'wallet.png': [139, 139, 158, 255],
  'wallet-active.png': [0, 230, 118, 255],
  'profile.png': [139, 139, 158, 255],
  'profile-active.png': [0, 230, 118, 255],
}

Object.entries(icons).forEach(([name, color]) => {
  fs.writeFileSync(path.join(outDir, name), createSolidPng(48, color))
})

console.log('Tab icons created in', outDir)
