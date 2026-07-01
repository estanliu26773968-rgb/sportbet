<template>
  <view class="blackjack-table">
    <view class="hand-block">
      <BlackjackHand
        role="dealer"
        label="庄家"
        :cards="dealerCards"
        :hand-value="dealerValue"
        :dealing="dealing"
      />
    </view>
    <view class="hand-block hand-block--player">
      <BlackjackHand
        role="player"
        label="玩家"
        :cards="playerCards"
        :hand-value="playerValue"
        :dealing="dealing"
        :blackjack="playerBlackjack"
        :bust="playerBust"
      />
    </view>
  </view>
</template>

<script setup>
import BlackjackHand from './BlackjackHand.vue'

defineProps({
  dealerCards: { type: Array, default: () => [] },
  playerCards: { type: Array, default: () => [] },
  dealerValue: { type: [Number, String], default: '?' },
  playerValue: { type: [Number, String], default: 0 },
  playerBlackjack: { type: Boolean, default: false },
  playerBust: { type: Boolean, default: false },
  dealing: { type: Boolean, default: false },
})
</script>

<style scoped lang="scss">
.blackjack-table {
  padding: 32rpx 24rpx;
  border-radius: 20rpx;
  background: radial-gradient(ellipse at center, #1b5e3a 0%, #0d3320 100%);
  border: 4rpx solid rgba(184, 134, 11, 0.45);
  box-shadow: inset 0 0 40rpx rgba(0, 0, 0, 0.35);
  display: flex;
  flex-direction: column;
  gap: 40rpx;
  min-height: 420rpx;
}

.hand-block--player {
  margin-top: 8rpx;
}
</style>
