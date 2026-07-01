<template>
  <view class="hand-row">
    <view class="hand-label">
      <text>{{ label }}</text>
      <text v-if="handValue != null" class="hand-value">{{ handValue }}</text>
    </view>
    <view class="hand-cards">
      <view
        v-for="(code, i) in cards"
        :key="`${role}-${i}-${code ?? 'hole'}`"
        class="playing-card"
        :class="{
          'playing-card--red': !isHidden(code) && cardMeta(code).red,
          'playing-card--black': !isHidden(code) && !cardMeta(code).red,
          'playing-card--hidden': isHidden(code),
          'playing-card--deal': dealing,
        }"
      >
        <view v-if="isHidden(code)" class="playing-card__back" />
        <template v-else>
          <text class="playing-card__rank">{{ cardMeta(code).rank }}</text>
          <text class="playing-card__suit">{{ cardMeta(code).suit }}</text>
        </template>
      </view>
    </view>
    <text v-if="blackjack" class="hand-badge">Blackjack!</text>
    <text v-else-if="bust" class="hand-badge hand-badge--bust">爆牌</text>
  </view>
</template>

<script setup>
import { formatCardCode } from '@/constants/blackjack.js'

defineProps({
  role: { type: String, default: 'player' },
  label: { type: String, default: '玩家' },
  cards: { type: Array, default: () => [] },
  handValue: { type: [Number, String], default: 0 },
  dealing: { type: Boolean, default: false },
  blackjack: { type: Boolean, default: false },
  bust: { type: Boolean, default: false },
})

function isHidden(code) {
  return code == null
}

function cardMeta(code) {
  return formatCardCode(code)
}
</script>

<style scoped lang="scss">
.hand-row {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.hand-label {
  display: flex;
  align-items: center;
  gap: 16rpx;
  color: rgba(255, 255, 255, 0.85);
  font-size: 26rpx;
}

.hand-value {
  font-size: 36rpx;
  font-weight: 700;
  color: #ffd54f;
}

.hand-cards {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  min-height: 132rpx;
}

.playing-card {
  width: 96rpx;
  height: 132rpx;
  border-radius: 12rpx;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.12);
  box-shadow: 0 6rpx 16rpx rgba(0, 0, 0, 0.25);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4rpx;
  font-weight: 700;

  &--deal {
    animation: deal-in 0.45s ease-out;
  }

  &--red {
    color: #c62828;
  }

  &--black {
    color: #1a1a1a;
  }

  &--hidden {
    background: linear-gradient(135deg, #1e3a5f, #0d2137);
    border-color: rgba(255, 255, 255, 0.15);
  }
}

.playing-card__rank {
  font-size: 32rpx;
}

.playing-card__suit {
  font-size: 36rpx;
}

.playing-card__back {
  width: 64rpx;
  height: 88rpx;
  border-radius: 8rpx;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.hand-badge {
  align-self: flex-start;
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  background: rgba(255, 213, 79, 0.2);
  color: #ffd54f;
  font-size: 22rpx;
  font-weight: 700;

  &--bust {
    background: rgba(229, 57, 53, 0.25);
    color: #ef9a9a;
  }
}

@keyframes deal-in {
  from {
    opacity: 0;
    transform: translateY(-24rpx) scale(0.85);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>
