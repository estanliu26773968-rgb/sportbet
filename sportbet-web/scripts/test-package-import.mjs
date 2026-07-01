/**
 * 包号解析器自测脚本（无需 vitest）
 * 运行：node scripts/test-package-import.mjs
 */
import {
  parsePackageImportCorrect,
  parsePackageImportBuggy,
} from '../src/utils/lottery/packageImportParser.js'

const A = '01,05,12,18,25,33|08'
const B = '02,06,13,19,26,30|09'
const C = '03,07,14,20,27,31|10'
const D = '04,08,15,21,28,32|11'

const CASES = [
  {
    id: 'IMP-01',
    name: '重复在开头',
    lines: [A, A, B, C],
    expectUnique: 3,
    buggyMayDrop: true,
  },
  {
    id: 'IMP-02',
    name: '重复在中间',
    lines: [A, B, B, C],
    expectUnique: 3,
    buggyMayDrop: false,
  },
  {
    id: 'IMP-03',
    name: '重复在末尾',
    lines: [A, B, C, C],
    expectUnique: 3,
    buggyMayDrop: false,
  },
  {
    id: 'IMP-04',
    name: '连续 AAA',
    lines: [A, A, A, B],
    expectUnique: 2,
    buggyMayDrop: false,
  },
  {
    id: 'IMP-05',
    name: '间隔 A B A C',
    lines: [A, B, A, C],
    expectUnique: 3,
    buggyMayDrop: true,
  },
  {
    id: 'IMP-06',
    name: '全唯一对照',
    lines: [A, B, C, D],
    expectUnique: 4,
    buggyMayDrop: false,
  },
]

let passed = 0
let failed = 0

for (const c of CASES) {
  const text = c.lines.join('\n')
  const correct = parsePackageImportCorrect(text)
  const buggy = parsePackageImportBuggy(text)

  const okCorrect = correct.uniqueCount === c.expectUnique
  const okBuggyLe = buggy.uniqueCount <= correct.uniqueCount

  if (okCorrect && okBuggyLe) {
    console.log(`✅ ${c.id} ${c.name} correct=${correct.uniqueCount} buggy=${buggy.uniqueCount}`)
    passed += 1
  } else {
    console.log(`❌ ${c.id} ${c.name} expected=${c.expectUnique} correct=${correct.uniqueCount} buggy=${buggy.uniqueCount}`)
    failed += 1
  }

  if (c.buggyMayDrop && buggy.uniqueCount >= correct.uniqueCount) {
    console.log(`   ⚠️  ${c.id} 预期 buggy 会丢注，但 buggy=${buggy.uniqueCount} 未复现`)
  }
}

console.log(`\nDone: ${passed} passed, ${failed} failed`)
process.exit(failed > 0 ? 1 : 0)
