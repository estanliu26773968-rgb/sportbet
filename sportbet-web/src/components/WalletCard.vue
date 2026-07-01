<template>
  <router-link class="wallet-card" to="/wallet">
    <span class="wallet-label">余额</span>
    <span class="wallet-amount">{{ displayBalance }}</span>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import { formatMoney } from '@/utils/format'

const props = defineProps({
  balance: {
    type: [Number, String],
    default: null,
  },
  currency: {
    type: String,
    default: 'CNY',
  },
})

const displayBalance = computed(() => formatMoney(props.balance, props.currency))
</script>

<style scoped lang="scss">
.wallet-card {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  background: color-mix(in srgb, var(--bg-elevated) 90%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: var(--border-radius);
  text-decoration: none;
  transition: background 0.2s, border-color 0.2s;

  &:hover {
    background: var(--bg-hover);
    border-color: rgba(0, 231, 1, 0.25);
  }
}

.wallet-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.wallet-amount {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-success);
  font-variant-numeric: tabular-nums;
}
</style>
