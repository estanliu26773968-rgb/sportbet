<template>
  <view class="dt-board">
    <text class="section-title">主玩法</text>
    <view class="bet-row bet-row--main">
      <view
        v-for="zone in DT_MAIN_BETS"
        :key="zone.type"
        class="bet-chip"
        :class="[
          `bet-chip--${zone.color}`,
          { 'bet-chip--active': selectedZones.includes(zone.type) },
        ]"
        @click="!disabled && $emit('toggle-zone', zone.type)"
      >
        <text class="bet-label">{{ zone.label }}</text>
        <text class="bet-odds">{{ zone.odds }}</text>
      </view>
    </view>

    <text class="section-title">边注</text>
    <view class="bet-row">
      <view
        v-for="zone in DT_SIDE_BETS"
        :key="zone.type"
        class="bet-chip bet-chip--side"
        :class="{ 'bet-chip--active': selectedZones.includes(zone.type) }"
        @click="!disabled && $emit('toggle-zone', zone.type)"
      >
        <text class="bet-label">{{ zone.label }}</text>
        <text class="bet-odds">{{ zone.odds }}</text>
      </view>
    </view>

    <view class="chip-control">
      <text class="control-label">每注金额</text>
      <input
        class="chip-input"
        type="digit"
        :value="String(chipAmount)"
        :disabled="disabled"
        @input="onChipInput"
      />
    </view>

    <view v-if="pendingBets.length" class="pending-list">
      <text class="pending-title">本局下注</text>
      <view v-for="(bet, i) in pendingBets" :key="i" class="pending-row">
        <text>{{ betLabel(bet.betType) }} · {{ formatMoney(bet.amount) }}</text>
        <text class="remove" @click="!disabled && $emit('remove-bet', i)">×</text>
      </view>
      <text class="pending-total">合计 {{ formatMoney(totalPending) }}</text>
    </view>

    <view class="actions">
      <button
        class="action-btn secondary"
        :disabled="disabled || !selectedZones.length"
        @click="$emit('add-bets')"
      >
        添加选中注
      </button>
      <button
        class="action-btn primary"
        :loading="busy"
        :disabled="disabled || dealing || !pendingBets.length"
        @click="$emit('deal')"
      >
        {{ dealing ? '开牌中…' : '下注开牌' }}
      </button>
      <button
        v-if="pendingBets.length"
        class="action-btn secondary"
        :disabled="disabled"
        @click="$emit('clear-bets')"
      >
        清空
      </button>
    </view>
  </view>
</template>

<script setup>
import { formatMoney } from '@sportbet/shared'
import { DT_MAIN_BETS, DT_SIDE_BETS, betLabel } from '@/constants/dragontiger.js'

defineProps({
  selectedZones: { type: Array, default: () => [] },
  chipAmount: { type: Number, default: 50 },
  pendingBets: { type: Array, default: () => [] },
  totalPending: { type: Number, default: 0 },
  disabled: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
  dealing: { type: Boolean, default: false },
})

const emit = defineEmits([
  'toggle-zone',
  'update:chip-amount',
  'add-bets',
  'remove-bet',
  'clear-bets',
  'deal',
])

function onChipInput(e) {
  const val = Number(e.detail.value)
  if (!Number.isNaN(val)) emit('update:chip-amount', val)
}
</script>

<style scoped lang="scss">
.dt-board {
  padding: 24rpx;
  background: var(--bg-elevated);
  border-radius: 16rpx;
}

.section-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  margin-bottom: 16rpx;
  color: var(--text-primary);
}

.bet-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-bottom: 24rpx;
}

.bet-chip {
  padding: 16rpx 20rpx;
  border-radius: 12rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.1);
  min-width: 140rpx;
  text-align: center;
}

.bet-chip--active {
  border-color: var(--color-primary);
  background: rgba(76, 175, 80, 0.15);
}

.bet-chip--dragon { border-color: rgba(231, 76, 60, 0.4); }
.bet-chip--tiger { border-color: rgba(52, 152, 219, 0.4); }
.bet-chip--tie { border-color: rgba(241, 196, 15, 0.4); }

.bet-label {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.bet-odds {
  font-size: 22rpx;
  color: var(--text-secondary);
}

.chip-control {
  margin-bottom: 20rpx;
}

.control-label {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-bottom: 8rpx;
}

.chip-input {
  background: rgba(0, 0, 0, 0.3);
  border-radius: 8rpx;
  padding: 16rpx;
  color: var(--text-primary);
}

.pending-list {
  margin-bottom: 20rpx;
}

.pending-title {
  font-size: 26rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.pending-row {
  display: flex;
  justify-content: space-between;
  padding: 12rpx 0;
  border-bottom: 1px dashed rgba(255, 255, 255, 0.08);
  font-size: 24rpx;
  color: var(--text-secondary);
}

.remove {
  color: #e74c3c;
  font-size: 32rpx;
}

.pending-total {
  display: block;
  margin-top: 8rpx;
  font-size: 26rpx;
  color: var(--color-primary);
}

.actions {
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.action-btn {
  border-radius: 12rpx;
  font-size: 28rpx;
}

.action-btn.primary {
  background: var(--color-primary);
  color: #0a0f0a;
}

.action-btn.secondary {
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.15);
  color: var(--text-primary);
}
</style>
