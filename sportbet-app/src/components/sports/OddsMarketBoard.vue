<template>
  <view class="odds-markets">
    <view v-if="!groupedOdds.length" class="empty">
      <text>暂无盘口数据</text>
    </view>
    <view
      v-for="group in groupedOdds"
      :key="group.marketType"
      class="market-group"
    >
      <text class="market-title">{{ group.title }}</text>
      <OddsGrid
        :odds="group.items"
        :selected-odds-id="selectedOddsId"
        :parlay-odds-ids="parlayOddsIds"
        @select="$emit('select', $event)"
      />
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import OddsGrid from '@/components/sports/OddsGrid.vue'

const props = defineProps({
  odds: { type: Array, default: () => [] },
  selectedOddsId: { type: [Number, String], default: null },
  parlayOddsIds: { type: Array, default: () => [] },
})

defineEmits(['select'])

const MARKET_ORDER = ['1X2', 'HANDICAP', 'OVER_UNDER']

const groupedOdds = computed(() => {
  const map = new Map()
  for (const odd of props.odds) {
    const key = odd.marketType || odd.market || 'OTHER'
    if (!map.has(key)) {
      map.set(key, {
        marketType: key,
        title: odd.marketTypeDesc || key,
        items: [],
      })
    }
    map.get(key).items.push(odd)
  }
  return Array.from(map.values()).sort((a, b) => {
    const left = MARKET_ORDER.indexOf(a.marketType)
    const right = MARKET_ORDER.indexOf(b.marketType)
    return (left === -1 ? 99 : left) - (right === -1 ? 99 : right)
  })
})
</script>

<style scoped lang="scss">
.odds-markets {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.market-group {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.market-title {
  font-size: 28rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.empty {
  text-align: center;
  padding: 40rpx;
  color: var(--text-secondary);
  font-size: 28rpx;
}
</style>
