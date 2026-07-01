<template>
  <view class="reel-machine" :class="`reel-machine--${uiState.toLowerCase()}`">
    <view v-if="scatterCount >= 3" class="badge badge--scatter">SCATTER ×{{ scatterCount }}</view>
    <view v-if="wildCount > 0" class="badge badge--wild">WILD ×{{ wildCount }}</view>

    <view class="reel-frame">
      <view class="reel-grid">
        <view
          v-for="col in reelCount"
          :key="col"
          class="reel-col"
          :class="{ 'is-stopped': stoppedColumns.has(col - 1), 'is-spinning': !stoppedColumns.has(col - 1) && uiState !== 'IDLE' }"
        >
          <view
            v-for="row in rowCount"
            :key="`${col}-${row}`"
            class="reel-cell"
            :class="cellClass(row - 1, col - 1)"
          >
            <text class="emoji">{{ cellEmoji(row - 1, col - 1) }}</text>
            <text class="label">{{ cellLabel(row - 1, col - 1) }}</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { buildHighlightCells, DECOR_SYMBOLS, symbolDisplay } from '@/constants/reelSlot.js'

const props = defineProps({
  reelCount: { type: Number, default: 3 },
  rowCount: { type: Number, default: 3 },
  uiState: { type: String, default: 'IDLE' },
  finalGrid: { type: Array, default: () => [] },
  paylineHits: { type: Array, default: () => [] },
  scatterCount: { type: Number, default: 0 },
  wildCount: { type: Number, default: 0 },
})

const displayGrid = ref([])
const stoppedColumns = ref(new Set())
let decorTimer = null
let stopTimer = null
let decorTick = 0

const highlightCells = computed(() => {
  if (props.uiState !== 'SETTLED') return new Set()
  return buildHighlightCells(props.paylineHits)
})

watch(
  () => props.uiState,
  (state) => {
    clearTimers()
    if (state === 'SPINNING') {
      stoppedColumns.value = new Set()
      displayGrid.value = blankGrid()
      decorTimer = setInterval(() => {
        decorTick += 1
        displayGrid.value = decorGrid()
      }, 80)
      return
    }
    if (state === 'STOPPING') {
      clearInterval(decorTimer)
      startColumnStop()
      return
    }
    if (state === 'SETTLED' || state === 'IDLE') {
      displayGrid.value = cloneGrid(props.finalGrid)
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
  return Array.from({ length: props.rowCount }, (_, row) =>
    Array.from({ length: props.reelCount }, (_, col) =>
      DECOR_SYMBOLS[(decorTick + row + col) % DECOR_SYMBOLS.length],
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
    if (col < props.reelCount) stopTimer = setTimeout(stopNext, 520)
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
  const key = `${row}-${col}`
  return {
    'is-highlight': highlightCells.value.has(key),
    'is-scatter': sym === 'SCATTER',
    'is-wild': sym === 'WILD',
  }
}
</script>

<style scoped lang="scss">
.reel-machine {
  position: relative;
}

.badge {
  position: absolute;
  top: -12rpx;
  z-index: 2;
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  font-size: 20rpx;
  font-weight: 700;

  &--scatter {
    right: 12rpx;
    background: #508cff;
    color: #fff;
  }

  &--wild {
    left: 12rpx;
    background: #ffc800;
    color: #1a1200;
  }
}

.reel-frame {
  padding: 20rpx;
  border-radius: 24rpx;
  background: linear-gradient(145deg, #1a1f2e, #0d1117);
  border: 2rpx solid rgba(255, 215, 0, 0.35);
}

.reel-grid {
  display: flex;
  gap: 12rpx;
}

.reel-col {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12rpx;

  &.is-spinning .reel-cell {
    opacity: 0.85;
  }

  &.is-stopped .reel-cell {
    animation: land 0.35s ease-out;
  }
}

@keyframes land {
  0% { transform: scale(1.06); }
  100% { transform: scale(1); }
}

.reel-cell {
  min-height: 120rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6rpx;
  border-radius: 12rpx;
  background: rgba(255, 255, 255, 0.06);

  &.is-highlight {
    background: rgba(0, 230, 118, 0.2);
    border: 2rpx solid rgba(0, 230, 118, 0.6);
  }

  &.is-scatter {
    border: 2rpx solid rgba(80, 140, 255, 0.5);
  }

  &.is-wild {
    border: 2rpx solid rgba(255, 200, 0, 0.55);
  }
}

.emoji {
  font-size: 44rpx;
  line-height: 1;
}

.label {
  font-size: 20rpx;
  color: var(--text-secondary);
}

.reel-machine--settled .reel-frame {
  border-color: rgba(0, 230, 118, 0.55);
}
</style>
