<template>
  <div class="payment-status" :class="statusClass">
    <span class="status-dot" />
    <span class="status-label">{{ statusLabel }}</span>
    <span v-if="hint" class="status-hint">{{ hint }}</span>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { PAYMENT_UI_STATUS, PAYMENT_UI_STATUS_LABELS } from '@/constants/mockPaymentGateway'

const props = defineProps({
  status: {
    type: String,
    default: PAYMENT_UI_STATUS.WAITING,
  },
  hint: {
    type: String,
    default: '',
  },
})

const statusLabel = computed(() => PAYMENT_UI_STATUS_LABELS[props.status] || props.status)

const statusClass = computed(() => `is-${props.status.toLowerCase()}`)
</script>

<style scoped lang="scss">
.payment-status {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  border-radius: var(--border-radius);
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--text-secondary);
}

.status-label {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.status-hint {
  flex: 1 1 100%;
  font-size: 13px;
  color: var(--text-secondary);
}

.is-waiting .status-dot {
  background: #ffc107;
}

.is-processing .status-dot {
  background: #409eff;
  animation: pulse 1.2s ease-in-out infinite;
}

.is-success .status-dot {
  background: var(--color-success);
}

.is-failed .status-dot {
  background: var(--color-danger);
}

@keyframes pulse {
  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0.35;
  }
}
</style>
