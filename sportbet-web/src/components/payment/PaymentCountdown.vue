<template>
  <div class="payment-countdown" :class="{ expired: isExpired }">
    <span class="countdown-label">支付倒计时</span>
    <span class="countdown-value">{{ displayText }}</span>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  expireAt: { type: String, default: '' },
})

const now = ref(Date.now())
let timer = null

const expireMs = computed(() => {
  if (!props.expireAt) return null
  const ms = Date.parse(props.expireAt)
  return Number.isNaN(ms) ? null : ms
})

const remainingMs = computed(() => {
  if (expireMs.value == null) return null
  return Math.max(0, expireMs.value - now.value)
})

const isExpired = computed(() => expireMs.value != null && remainingMs.value === 0)

const displayText = computed(() => {
  if (!props.expireAt) return '—'
  if (expireMs.value == null) return props.expireAt
  if (isExpired.value) return '已过期'

  const totalSec = Math.floor(remainingMs.value / 1000)
  const min = Math.floor(totalSec / 60)
  const sec = totalSec % 60
  return `${String(min).padStart(2, '0')}:${String(sec).padStart(2, '0')}`
})

function startTimer() {
  stopTimer()
  timer = window.setInterval(() => {
    now.value = Date.now()
  }, 1000)
}

function stopTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

watch(() => props.expireAt, () => {
  now.value = Date.now()
  startTimer()
})

onMounted(startTimer)
onBeforeUnmount(stopTimer)
</script>

<style scoped lang="scss">
.payment-countdown {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  border-radius: var(--border-radius);
  background: rgba(255, 193, 7, 0.08);
  border: 1px solid rgba(255, 193, 7, 0.25);

  &.expired {
    background: rgba(255, 68, 68, 0.08);
    border-color: rgba(255, 68, 68, 0.25);
  }
}

.countdown-label {
  font-size: 13px;
  color: var(--text-secondary);
}

.countdown-value {
  font-size: 18px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: #ffc107;
}

.expired .countdown-value {
  color: var(--color-danger);
}
</style>
