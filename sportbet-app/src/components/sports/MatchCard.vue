<template>
  <view class="match-card" @click="$emit('select', match)">
    <view class="match-head">
      <text class="league">{{ match.leagueName || '联赛' }}</text>
      <text class="status" :class="`status--${match.matchStatus}`">{{ statusLabel }}</text>
    </view>
    <view class="teams">
      <text class="team">{{ match.homeTeam }}</text>
      <text class="vs">VS</text>
      <text class="team">{{ match.awayTeam }}</text>
    </view>
    <view v-if="hasScore" class="score">
      {{ match.homeScore ?? 0 }} - {{ match.awayScore ?? 0 }}
    </view>
    <text class="time">{{ formatTime(match.matchTime) }}</text>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  match: { type: Object, required: true },
})

defineEmits(['select'])

const STATUS_MAP = {
  0: '未开始',
  1: '进行中',
  2: '已结束',
}

const statusLabel = computed(() => {
  return props.match.matchStatusDesc || STATUS_MAP[props.match.matchStatus] || '—'
})

const hasScore = computed(() => props.match.matchStatus === 1 || props.match.matchStatus === 2)

function formatTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  })
}
</script>

<style scoped lang="scss">
.match-card {
  background: var(--bg-card);
  border-radius: 16rpx;
  padding: 24rpx;
  border: 1px solid var(--border-color);
  margin-bottom: 20rpx;
}

.match-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.league {
  font-size: 24rpx;
  color: var(--text-secondary);
}

.status {
  font-size: 22rpx;
  color: var(--color-primary);

  &--2 {
    color: var(--text-secondary);
  }
}

.teams {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}

.team {
  flex: 1;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.vs {
  font-size: 24rpx;
  color: var(--text-secondary);
}

.score {
  margin-top: 12rpx;
  font-size: 36rpx;
  font-weight: 700;
  color: var(--color-primary);
  text-align: center;
}

.time {
  display: block;
  margin-top: 12rpx;
  font-size: 22rpx;
  color: var(--text-secondary);
}
</style>
