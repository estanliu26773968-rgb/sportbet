<template>
  <view v-if="visible" class="result-overlay" @click="$emit('close')">
    <view class="result-card" :class="`result-card--${tone}`" @click.stop>
      <text class="result-label">{{ label }}</text>
      <text class="result-title">{{ title }}</text>
      <text v-if="payout != null" class="result-payout">派彩 {{ formatMoney(payout) }}</text>
      <text v-if="meta" class="result-meta">{{ meta }}</text>
      <slot />
      <button class="result-btn" @click="$emit('close')">{{ closeText }}</button>
    </view>
  </view>
</template>

<script setup>
import { formatMoney } from '@sportbet/shared'

defineProps({
  visible: { type: Boolean, default: false },
  label: { type: String, default: '本局结算' },
  title: { type: String, default: '' },
  payout: { type: Number, default: null },
  meta: { type: String, default: '' },
  tone: { type: String, default: 'win' },
  closeText: { type: String, default: '继续' },
})

defineEmits(['close'])
</script>

<style scoped lang="scss">
.result-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.65);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 999;
  padding: 32rpx;
}

.result-card {
  width: 100%;
  max-width: 560rpx;
  padding: 48rpx 36rpx;
  border-radius: 24rpx;
  text-align: center;
  animation: settle-pop 0.45s ease-out;

  &--win {
    background: linear-gradient(160deg, #1b5e20, #0d3311);
    border: 2rpx solid #66bb6a;
  }

  &--lose {
    background: linear-gradient(160deg, #4a1515, #2d0a0a);
    border: 2rpx solid #ef5350;
  }

  &--push {
    background: linear-gradient(160deg, #37474f, #263238);
    border: 2rpx solid #90a4ae;
  }

  &--info {
    background: linear-gradient(160deg, #1a237e, #0d1642);
    border: 2rpx solid rgba(255, 255, 255, 0.2);
  }
}

.result-label {
  display: block;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 0.08em;
}

.result-title {
  display: block;
  margin: 16rpx 0 24rpx;
  font-size: 56rpx;
  font-weight: 800;
  color: #fff;
}

.result-payout {
  display: block;
  margin-bottom: 12rpx;
  font-size: 36rpx;
  font-weight: 700;
  color: #ffd54f;
}

.result-meta {
  display: block;
  margin-bottom: 28rpx;
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.65);
}

.result-btn {
  width: 100%;
  background: var(--color-primary, #00e676);
  color: #0a0f0a;
  font-weight: 700;
}

@keyframes settle-pop {
  from {
    opacity: 0;
    transform: scale(0.7);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}
</style>
