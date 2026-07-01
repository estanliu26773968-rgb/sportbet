<template>
  <div class="ssq-picker">
    <div class="picker-section">
      <div class="picker-header">
        <span>红球（选 6 个，1-33）</span>
        <el-button link type="primary" @click="clearRed">清空</el-button>
      </div>
      <div class="ball-grid">
        <button
          v-for="num in redRange"
          :key="`red-${num}`"
          type="button"
          class="ball ball--red"
          :class="{ 'is-selected': selectedRed.has(num) }"
          @click="toggleRed(num)"
        >
          {{ pad(num) }}
        </button>
      </div>
    </div>

    <div class="picker-section">
      <div class="picker-header">
        <span>蓝球（选 1 个，1-16）</span>
        <el-button link type="primary" @click="blueBall = null">清空</el-button>
      </div>
      <div class="ball-grid">
        <button
          v-for="num in blueRange"
          :key="`blue-${num}`"
          type="button"
          class="ball ball--blue"
          :class="{ 'is-selected': blueBall === num }"
          @click="blueBall = num"
        >
          {{ pad(num) }}
        </button>
      </div>
    </div>

    <div v-if="betNumbers" class="picker-preview">
      投注号码：{{ formatBetNumbers(betNumbers) }}
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { buildSsqBetNumbers, formatBetNumbers } from '@/constants/lottery'

const emit = defineEmits(['update:betNumbers'])

const selectedRed = ref(new Set())
const blueBall = ref(null)

const redRange = Array.from({ length: 33 }, (_, i) => i + 1)
const blueRange = Array.from({ length: 16 }, (_, i) => i + 1)

const betNumbers = computed(() => {
  if (selectedRed.value.size !== 6 || blueBall.value == null) {
    return ''
  }
  return buildSsqBetNumbers([...selectedRed.value], blueBall.value)
})

watch(betNumbers, (value) => {
  emit('update:betNumbers', value)
})

function pad(num) {
  return String(num).padStart(2, '0')
}

function toggleRed(num) {
  const next = new Set(selectedRed.value)
  if (next.has(num)) {
    next.delete(num)
  } else if (next.size < 6) {
    next.add(num)
  }
  selectedRed.value = next
}

function clearRed() {
  selectedRed.value = new Set()
}

function reset() {
  selectedRed.value = new Set()
  blueBall.value = null
}

defineExpose({ reset, isValid: () => Boolean(betNumbers.value) })
</script>

<style scoped lang="scss">
.ssq-picker {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.picker-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.picker-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-secondary);
}

.ball-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.ball {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: var(--bg-elevated);
  color: var(--text-primary);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s;

  &:hover {
    transform: scale(1.05);
  }

  &--red.is-selected {
    background: #ef4444;
    border-color: #ef4444;
    box-shadow: 0 0 0 2px rgba(239, 68, 68, 0.25);
  }

  &--blue.is-selected {
    background: #3b82f6;
    border-color: #3b82f6;
    box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.25);
  }
}

.picker-preview {
  padding: 12px;
  border-radius: var(--border-radius);
  background: rgba(0, 231, 1, 0.08);
  font-size: 13px;
  color: var(--text-primary);
}
</style>
