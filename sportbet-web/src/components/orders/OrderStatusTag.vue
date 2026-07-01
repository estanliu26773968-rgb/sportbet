<template>
  <span class="order-status" :class="statusClass">{{ label }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: Number,
    default: null,
  },
  statusDesc: {
    type: String,
    default: '',
  },
  displayStatus: {
    type: String,
    default: '',
  },
})

const label = computed(() => {
  return props.statusDesc || props.displayStatus || '未知'
})

const statusClass = computed(() => {
  switch (props.status) {
    case 0:
      return 'order-status--pending'
    case 1:
      return 'order-status--frozen'
    case 2:
      return 'order-status--settled'
    case 3:
      return 'order-status--cancelled'
    default:
      return 'order-status--default'
  }
})
</script>

<style scoped lang="scss">
.order-status {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;

  &--pending {
    color: #60a5fa;
    background: rgba(96, 165, 250, 0.12);
  }

  &--frozen {
    color: #fbbf24;
    background: rgba(251, 191, 36, 0.12);
  }

  &--settled {
    color: var(--color-success);
    background: rgba(0, 231, 1, 0.12);
  }

  &--cancelled {
    color: var(--color-danger);
    background: rgba(255, 68, 68, 0.12);
  }

  &--default {
    color: var(--text-secondary);
    background: var(--bg-elevated);
  }
}
</style>
