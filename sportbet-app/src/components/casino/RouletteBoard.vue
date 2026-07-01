<template>
  <view class="roulette-board">
    <text class="board-title">下注区域</text>
    <view class="bet-zones">
      <view
        v-for="zone in RL_BET_ZONES"
        :key="zone.type"
        class="bet-zone"
        :class="[
          `bet-zone--${zone.type.toLowerCase()}`,
          { 'bet-zone--active': selectedZones.includes(zone.type) },
        ]"
        @click="!disabled && emit('toggle-zone', zone.type)"
      >
        <text class="bet-zone__label">{{ zone.label }}</text>
        <text class="bet-zone__odds">{{ zone.odds }}</text>
      </view>
    </view>

    <view v-if="selectedZones.includes('STRAIGHT')" class="straight-picker">
      <text class="field-label">单号 0-36</text>
      <slider
        :value="straightNumber"
        :min="0"
        :max="36"
        :step="1"
        :disabled="disabled"
        activeColor="#00e676"
        @change="onStraightChange"
      />
      <text class="straight-value">选中号码：{{ straightNumber }}</text>
    </view>

    <view class="chip-row">
      <text class="field-label">每注金额</text>
      <uni-easyinput
        :model-value="String(chipAmount)"
        type="digit"
        :disabled="disabled"
        @update:model-value="emit('update:chipAmount', Number($event) || 0)"
      />
      <view class="quick-chips">
        <button
          v-for="n in quickChips"
          :key="n"
          size="mini"
          class="chip-btn"
          :disabled="disabled"
          @click="emit('update:chipAmount', n)"
        >
          {{ n }}
        </button>
      </view>
    </view>

    <view v-if="pendingBets.length" class="pending-bets">
      <text class="pending-title">本局下注</text>
      <view v-for="(bet, i) in pendingBets" :key="`${bet.betType}-${i}`" class="pending-row">
        <text>{{ formatBet(bet) }}</text>
        <text class="remove" @click="!disabled && emit('remove-bet', i)">×</text>
      </view>
      <text class="pending-total">合计 {{ formatMoney(totalPending) }}</text>
    </view>

    <view class="board-actions">
      <button size="mini" :disabled="disabled || !selectedZones.length" @click="emit('add-bets')">
        添加选中注
      </button>
      <button
        class="spin-btn"
        :loading="busy"
        :disabled="disabled || !pendingBets.length"
        @click="emit('spin')"
      >
        {{ spinning ? '开奖中…' : '转动轮盘' }}
      </button>
      <button v-if="pendingBets.length" size="mini" :disabled="disabled" @click="emit('clear-bets')">
        清空
      </button>
    </view>
  </view>
</template>

<script setup>
import { RL_BET_ZONES, betZoneLabel } from '@/constants/roulette.js'
import { formatMoney } from '@sportbet/shared'

const props = defineProps({
  selectedZones: { type: Array, default: () => [] },
  chipAmount: { type: Number, default: 50 },
  straightNumber: { type: Number, default: 7 },
  pendingBets: { type: Array, default: () => [] },
  totalPending: { type: Number, default: 0 },
  disabled: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
  spinning: { type: Boolean, default: false },
})

const emit = defineEmits([
  'toggle-zone',
  'update:chipAmount',
  'update:straightNumber',
  'add-bets',
  'remove-bet',
  'clear-bets',
  'spin',
])

const quickChips = [10, 50, 100, 500]

function formatBet(bet) {
  const label = betZoneLabel(bet.betType)
  if (bet.betType === 'STRAIGHT' && bet.number != null) {
    return `${label} ${bet.number} · ${formatMoney(bet.amount)}`
  }
  return `${label} · ${formatMoney(bet.amount)}`
}

function onStraightChange(e) {
  emit('update:straightNumber', Number(e.detail?.value ?? e.detail))
}
</script>

<style scoped lang="scss">
.roulette-board {
  padding: 24rpx;
  background: var(--bg-elevated, #1a1d24);
  border-radius: 16rpx;
}

.board-title {
  display: block;
  margin-bottom: 20rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.bet-zones {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12rpx;
  margin-bottom: 20rpx;
}

.bet-zone {
  padding: 20rpx 12rpx;
  border-radius: 12rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.04);
  text-align: center;

  &--active {
    border-color: var(--color-primary, #00e676);
    background: rgba(0, 230, 118, 0.08);
  }

  &--red {
    border-color: rgba(229, 57, 53, 0.35);
  }

  &--black {
    border-color: rgba(66, 66, 66, 0.6);
  }
}

.bet-zone__label {
  display: block;
  font-size: 28rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.bet-zone__odds {
  display: block;
  margin-top: 4rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}

.straight-picker {
  margin-bottom: 20rpx;
}

.straight-value {
  display: block;
  margin-top: 8rpx;
  font-size: 26rpx;
  color: var(--color-primary);
}

.field-label {
  display: block;
  margin-bottom: 12rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.chip-row {
  margin-bottom: 20rpx;
}

.quick-chips {
  display: flex;
  gap: 12rpx;
  margin-top: 12rpx;
}

.chip-btn {
  background: rgba(255, 255, 255, 0.06);
  color: var(--text-primary);
}

.pending-bets {
  margin-bottom: 20rpx;
}

.pending-title {
  display: block;
  margin-bottom: 8rpx;
  font-size: 26rpx;
  font-weight: 600;
}

.pending-row {
  display: flex;
  justify-content: space-between;
  padding: 8rpx 0;
  font-size: 24rpx;
  color: var(--text-secondary);
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.remove {
  color: #ef5350;
  font-size: 32rpx;
  padding: 0 8rpx;
}

.pending-total {
  display: block;
  margin-top: 8rpx;
  font-weight: 600;
  color: var(--color-primary);
}

.board-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.spin-btn {
  flex: 1;
  min-width: 200rpx;
  background: var(--color-primary);
  color: #0a0f0a;
  font-weight: 700;
}
</style>
