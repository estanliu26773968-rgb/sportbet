#!/usr/bin/env node
/**
 * Start sportbet-api with local Docker middleware ports (Windows-friendly).
 * Usage: npm run dev:server
 */
import { spawn } from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const jarDir = path.join(root, 'sportbet-server', 'sportbet-api', 'target')
const jars = fs.readdirSync(jarDir).filter((f) => f.startsWith('sportbet-api-') && f.endsWith('.jar'))
if (!jars.length) {
  console.error('JAR not found. Run: cd sportbet-server && mvn -pl sportbet-api -am package -DskipTests')
  process.exit(1)
}

const jar = path.join(jarDir, jars.sort().at(-1))

function resolveJavaBinary() {
  const candidates = [
    process.env.SPORTBET_JAVA_HOME
      ? path.join(process.env.SPORTBET_JAVA_HOME, 'bin', process.platform === 'win32' ? 'java.exe' : 'java')
      : null,
    process.platform === 'win32' ? 'D:\\java-17\\bin\\java.exe' : null,
    process.env.JAVA_HOME ? path.join(process.env.JAVA_HOME, 'bin', process.platform === 'win32' ? 'java.exe' : 'java') : null,
    'java',
  ].filter(Boolean)
  for (const candidate of candidates) {
    if (candidate === 'java' || fs.existsSync(candidate)) {
      return candidate
    }
  }
  return 'java'
}

const javaBin = resolveJavaBinary()
// Local Docker middleware ports override shell env (e.g. SPORTBET_REDIS_PORT=6380 breaks dev).
const env = {
  ...process.env,
  SPRING_PROFILES_ACTIVE: 'docker',
  SPORTBET_MYSQL_HOST: 'localhost',
  SPORTBET_MYSQL_PORT: '3308',
  SPORTBET_MYSQL_USER: 'sportbet',
  SPORTBET_MYSQL_PASSWORD: 'sportbet123',
  SPORTBET_REDIS_HOST: 'localhost',
  SPORTBET_REDIS_PORT: '6380',
  SPORTBET_RABBITMQ_HOST: 'localhost',
  SPORTBET_RABBITMQ_PORT: '5672',
  SPORTBET_RABBITMQ_USER: 'admin',
  SPORTBET_RABBITMQ_PASSWORD: 'admin',
}

console.log(`Starting ${path.basename(jar)} with ${javaBin} on :8080 (MySQL:${env.SPORTBET_MYSQL_PORT}, Redis:${env.SPORTBET_REDIS_PORT})`)
const child = spawn(javaBin, ['-jar', jar], { env, stdio: 'inherit', cwd: path.dirname(jar) })
child.on('exit', (code) => process.exit(code ?? 0))
