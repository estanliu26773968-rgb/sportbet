<template>
  <view class="odds-grid">
    <view v-if="!odds.length" class="empty">
      <text>暂无盘口数据</text>
    </view>
    <view
      v-for="odd in odds"
      :key="odd.oddsId"
      class="odd-item"
      :class="{
        'odd-item--selected': selectedOddsId === odd.oddsId,
        'odd-item--parlay': parlayOddsIds.includes(odd.oddsId),
        'odd-item--up': odd.trend === 'up',
        'odd-item--down': odd.trend === 'down',
        'odd-item--disabled': odd.status !== 0 && odd.status !== undefined,
      }"
      @click="handleSelect(odd)"
    >
      <text v-if="parlayOddsIds.includes(odd.oddsId)" class="parlay-tag">串</text>
      <text class="odd-label">{{ formatOddLabel(odd) }}</text>
      <text class="odd-value">@ {{ formatOdds(odd.odds) }}</text>
      <text v-if="odd.status === 1" class="odd-tag">暂停</text>
      <text v-else-if="odd.status === 2" class="odd-tag">关闭</text>
    </view>
  </view>
</template>

<script setup>
defineProps({
  odds: { type: Array, default: () => [] },
  selectedOddsId: { type: [Number, String], default: null },
  parlayOddsIds: { type: Array, default: () => [] },
})

const emit = defineEmits(['select'])

function formatOdds(value) {
  if (value == null) return '—'
  return Number(value).toFixed(2)
}

function formatOddLabel(odd) {
  const label = odd.selectionDesc || odd.selection || '选项'
  if (odd.handicap == null || odd.handicap === '') {
    return label
  }
  const line = Number(odd.handicap)
  const signed = line > 0 ? `+${line}` : String(line)
  return `${label} (${signed})`
}

function handleSelect(odd) {
  if (odd.status !== 0 && odd.status !== undefined) {
    uni.showToast({ title: '当前盘口不可选', icon: 'none' })
    return
  }
  emit('select', odd)
}
</script>

<style scoped lang="scss">
.odds-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
}

.empty {
  grid-column: 1 / -1;
  text-align: center;
  padding: 40rpx;
  color: var(--text-secondary);
  font-size: 28rpx;
}

.odd-item {
  background: var(--bg-elevated);
  border-radius: 12rpx;
  padding: 20rpx 12rpx;
  text-align: center;
  border: 2rpx solid transparent;
  position: relative;

  &--selected,
  &--parlay {
    border-color: var(--color-primary);
    background: rgba(0, 230, 118, 0.12);
  }

.parlay-tag {
  position: absolute;
  top: 6rpx;
  left: 6rpx;
  font-size: 18rpx;
  color: var(--color-primary);
  font-weight: 700;
}

  &--disabled {
    opacity: 0.5;
  }

  &--up .odd-value {
    color: #1fff20;
  }

  &--down .odd-value {
    color: var(--color-danger);
  }
}

.odd-label {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-bottom: 8rpx;
}

.odd-value {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  color: var(--color-primary);
}

.odd-tag {
  position: absolute;
  top: 8rpx;
  right: 8rpx;
  font-size: 18rpx;
  color: var(--color-warning);
}
</style>
