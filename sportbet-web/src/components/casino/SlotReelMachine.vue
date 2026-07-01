<template>
  <div class="reel-machine" :class="`reel-machine--${uiState.toLowerCase()}`">
    <div class="reel-machine__frame">
      <svg v-if="winLinePaths.length" class="reel-win-lines" viewBox="0 0 300 300" preserveAspectRatio="none">
        <path
          v-for="(d, idx) in winLinePaths"
          :key="idx"
          :d="d"
          class="reel-win-line"
          :style="{ animationDelay: `${idx * 0.15}s` }"
        />
      </svg>

      <div class="reel-grid" :style="gridStyle">
        <div
          v-for="col in reelCount"
          :key="col"
          class="reel-column"
          :class="{ 'is-stopped': stoppedColumns.has(col - 1), 'is-spinning': !stoppedColumns.has(col - 1) && uiState !== 'IDLE' }"
        >
          <div
            v-for="row in rowCount"
            :key="`${col}-${row}`"
            class="reel-cell"
            :class="cellClass(row - 1, col - 1)"
          >
            <span class="reel-cell__emoji">{{ cellEmoji(row - 1, col - 1) }}</span>
            <span class="reel-cell__label">{{ cellLabel(row - 1, col - 1) }}</span>
          </div>
        </div>
      </div>
    </div>

    <div v-if="scatterCount >= 3" class="reel-badge reel-badge--scatter">
      SCATTER ×{{ scatterCount }}
    </div>
    <div v-if="wildCount > 0" class="reel-badge reel-badge--wild">
      WILD ×{{ wildCount }}
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { buildHighlightCells, CLASSIC_3X3_PAYLINES, DECOR_SYMBOLS, REEL_SLOT_STATES, symbolDisplay } from '@/constants/reelSlot'

const props = defineProps({
  reelCount: { type: Number, default: 3 },
  rowCount: { type: Number, default: 3 },
  uiState: { type: String, default: REEL_SLOT_STATES.IDLE },
  /** 后端返回的最终矩阵 [row][col] */
  finalGrid: { type: Array, default: () => [] },
  paylineHits: { type: Array, default: () => [] },
  scatterCount: { type: Number, default: 0 },
  wildCount: { type: Number, default: 0 },
})

const displayGrid = ref([])
const stoppedColumns = ref(new Set())
const decorTick = ref(0)
let decorTimer = null
let stopTimer = null

const gridStyle = computed(() => ({
  gridTemplateColumns: `repeat(${props.reelCount}, 1fr)`,
}))

const highlightCells = computed(() => {
  if (props.uiState !== REEL_SLOT_STATES.SETTLED) return new Set()
  return buildHighlightCells(props.paylineHits)
})

const winLinePaths = computed(() => {
  if (props.uiState !== REEL_SLOT_STATES.SETTLED) return []
  const paths = []
  const cellW = 300 / props.reelCount
  const cellH = 300 / props.rowCount
  for (const hit of props.paylineHits) {
    if (!hit || hit.paylineIndex < 1) continue
    const line = CLASSIC_3X3_PAYLINES.find((p) => p.index === hit.paylineIndex)
    if (!line) continue
    const points = line.rows.map((row, col) => {
      const x = col * cellW + cellW / 2
      const y = row * cellH + cellH / 2
      return `${x},${y}`
    })
    paths.push(`M ${points.join(' L ')}`)
  }
  return paths
})

watch(
  () => props.uiState,
  (state) => {
    clearTimers()
    if (state === REEL_SLOT_STATES.SPINNING) {
      stoppedColumns.value = new Set()
      displayGrid.value = blankGrid()
      decorTimer = setInterval(() => {
        decorTick.value += 1
        displayGrid.value = decorGrid()
      }, 80)
      return
    }
    if (state === REEL_SLOT_STATES.STOPPING) {
      clearInterval(decorTimer)
      startColumnStop()
      return
    }
    if (state === REEL_SLOT_STATES.SETTLED) {
      displayGrid.value = cloneGrid(props.finalGrid)
      stoppedColumns.value = new Set(Array.from({ length: props.reelCount }, (_, i) => i))
    }
    if (state === REEL_SLOT_STATES.IDLE) {
      displayGrid.value = props.finalGrid?.length ? cloneGrid(props.finalGrid) : blankGrid()
      stoppedColumns.value = new Set(Array.from({ length: props.reelCount }, (_, i) => i))
    }
  },
  { immediate: true },
)

function blankGrid() {
  return Array.from({ length: props.rowCount }, () => Array.from({ length: props.reelCount }, () => ''))
}

function cloneGrid(grid) {
  return (grid || []).map((row) => [...row])
}

function decorGrid() {
  const tick = decorTick.value
  return Array.from({ length: props.rowCount }, (_, row) =>
    Array.from({ length: props.reelCount }, (_, col) =>
      DECOR_SYMBOLS[(tick + row + col) % DECOR_SYMBOLS.length],
    ),
  )
}

function startColumnStop() {
  const final = cloneGrid(props.finalGrid)
  let col = 0
  const stopNext = () => {
    if (col >= props.reelCount) return
    for (let row = 0; row < props.rowCount; row += 1) {
      if (!displayGrid.value[row]) displayGrid.value[row] = []
      displayGrid.value[row][col] = final[row]?.[col] || ''
    }
    stoppedColumns.value = new Set([...stoppedColumns.value, col])
    col += 1
    if (col < props.reelCount) {
      stopTimer = setTimeout(stopNext, 520)
    }
  }
  stopNext()
}

function clearTimers() {
  if (decorTimer) clearInterval(decorTimer)
  if (stopTimer) clearTimeout(stopTimer)
  decorTimer = null
  stopTimer = null
}

function cellSymbol(row, col) {
  return displayGrid.value[row]?.[col] || ''
}

function cellEmoji(row, col) {
  return symbolDisplay(cellSymbol(row, col)).emoji
}

function cellLabel(row, col) {
  return symbolDisplay(cellSymbol(row, col)).label
}

function cellClass(row, col) {
  const sym = cellSymbol(row, col)
  const meta = symbolDisplay(sym)
  const key = `${row}-${col}`
  return {
    [meta.class]: true,
    'is-highlight': highlightCells.value.has(key),
    'is-scatter': sym === 'SCATTER',
    'is-wild': sym === 'WILD',
  }
}
</script>

<style scoped lang="scss">
.reel-machine {
  position: relative;
  width: 100%;
  max-width: 420px;
  margin: 0 auto;
}

.reel-machine__frame {
  position: relative;
  padding: 14px;
  border-radius: 16px;
  background: linear-gradient(145deg, #1a1f2e, #0d1117);
  box-shadow: inset 0 0 0 2px rgba(255, 215, 0, 0.35), 0 12px 32px rgba(0, 0, 0, 0.45);
}

.reel-win-lines {
  position: absolute;
  inset: 14px;
  width: calc(100% - 28px);
  height: calc(100% - 28px);
  pointer-events: none;
  z-index: 2;
}

.reel-win-line {
  fill: none;
  stroke: #00e701;
  stroke-width: 4;
  stroke-linecap: round;
  stroke-dasharray: 8 6;
  animation: winLinePulse 1.2s ease-in-out infinite;
}

@keyframes winLinePulse {
  0%, 100% { stroke-opacity: 0.55; }
  50% { stroke-opacity: 1; }
}

.reel-grid {
  display: grid;
  gap: 8px;
  min-height: 280px;
}

.reel-column {
  display: flex;
  flex-direction: column;
  gap: 8px;
  border-radius: 10px;
  overflow: hidden;
  background: rgba(0, 0, 0, 0.35);

  &.is-spinning .reel-cell {
    animation: reelBlur 0.12s linear infinite;
  }

  &.is-stopped .reel-cell {
    animation: reelLand 0.35s ease-out;
  }
}

@keyframes reelBlur {
  0% { filter: blur(0); transform: translateY(-2px); }
  50% { filter: blur(1px); transform: translateY(2px); }
  100% { filter: blur(0); transform: translateY(-2px); }
}

@keyframes reelLand {
  0% { transform: scale(1.08); }
  100% { transform: scale(1); }
}

.reel-cell {
  flex: 1;
  min-height: 72px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.06);
  transition: box-shadow 0.25s, background 0.25s;

  &.is-highlight {
    background: rgba(0, 231, 1, 0.18);
    box-shadow: inset 0 0 0 2px rgba(0, 231, 1, 0.65);
  }

  &.is-scatter {
    box-shadow: inset 0 0 0 1px rgba(120, 180, 255, 0.5);
  }

  &.is-wild {
    box-shadow: inset 0 0 0 1px rgba(255, 215, 0, 0.55);
  }
}

.reel-cell__emoji {
  font-size: 28px;
  line-height: 1;
}

.reel-cell__label {
  font-size: 10px;
  color: var(--text-secondary);
}

.reel-badge {
  position: absolute;
  top: -8px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;

  &--scatter {
    right: 8px;
    background: rgba(80, 140, 255, 0.9);
    color: #fff;
  }

  &--wild {
    left: 8px;
    background: rgba(255, 200, 0, 0.9);
    color: #1a1200;
  }
}

.reel-machine--settled .reel-machine__frame {
  box-shadow: inset 0 0 0 2px rgba(0, 231, 1, 0.5), 0 12px 32px rgba(0, 0, 0, 0.45);
}
</style>
