<template>
  <div class="recharge-tabs">
    <div class="sub-tabs">
      <button
        type="button"
        class="sub-tab"
        :class="{ active: activeMode === 'fiat' }"
        @click="activeMode = 'fiat'"
      >
        法币充值
      </button>
      <button
        type="button"
        class="sub-tab"
        :class="{ active: activeMode === 'usdt' }"
        @click="activeMode = 'usdt'"
      >
        USDT 充值
      </button>
    </div>

    <RechargePanel
      v-if="activeMode === 'fiat'"
      @order-created="$emit('order-created', $event)"
      @recharged="$emit('recharged', $event)"
    />
    <CryptoRechargePanel
      v-else
      ref="cryptoRechargeRef"
      @recharged="$emit('recharged', $event)"
    />
  </div>
</template>

<script setup>
import { ref } from 'vue'
import CryptoRechargePanel from '@/components/wallet/CryptoRechargePanel.vue'
import RechargePanel from '@/components/wallet/RechargePanel.vue'

defineEmits(['order-created', 'recharged'])

const activeMode = ref('fiat')
const cryptoRechargeRef = ref()

defineExpose({
  setMode(mode) {
    if (mode === 'fiat' || mode === 'usdt') {
      activeMode.value = mode
    }
  },
  setChainType(chainType) {
    activeMode.value = 'usdt'
    cryptoRechargeRef.value?.setChainType(chainType)
  },
  reloadCryptoHistory: () => cryptoRechargeRef.value?.reload(),
})
</script>

<style scoped lang="scss">
.recharge-tabs {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sub-tabs {
  display: flex;
  gap: 8px;
}

.sub-tab {
  padding: 6px 14px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
  cursor: pointer;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 999px;

  &.active {
    color: var(--color-success);
    background: rgba(0, 231, 1, 0.08);
    border-color: rgba(0, 231, 1, 0.35);
  }
}
</style>
