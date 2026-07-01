<template>
  <router-link class="game-card" :to="tableLink">
    <div class="game-header">
      <span class="game-type">{{ gameTypeLabel }}</span>
      <span class="game-status" :class="statusClass">{{ statusText }}</span>
    </div>

    <h4 class="game-name">{{ table.tableName || table.tableCode }}</h4>

    <div class="game-meta">
      <span v-if="table.dealerName">荷官 {{ table.dealerName }}</span>
      <span v-if="table.onlinePlayers != null">{{ table.onlinePlayers }} 人在线</span>
    </div>

    <div class="game-limits">
      <span>限红 {{ formatAmount(table.minBet) }} - {{ formatAmount(table.maxBet) }}</span>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import { getLobbyPath, getPlayRoute } from '@/constants/casino'

const props = defineProps({
  table: {
    type: Object,
    required: true,
  },
})

const tableLink = computed(() => getPlayRoute(props.table) || getLobbyPath(props.table.gameType))

const GAME_TYPE_LABELS = {
  BACCARAT: '百家乐',
  DRAGON_TIGER: '龙虎',
  ROULETTE: '轮盘',
  SIC_BO: '骰宝',
}

const gameTypeLabel = computed(() => {
  return GAME_TYPE_LABELS[props.table.gameType] || props.table.gameType || '真人'
})

const statusText = computed(() => {
  return props.table.statusDesc || (props.table.status === 1 ? '开放' : '维护')
})

const statusClass = computed(() => {
  return props.table.status === 1 ? 'game-status--open' : 'game-status--closed'
})

function formatAmount(value) {
  if (value == null) return '—'
  return Number(value).toLocaleString('zh-CN')
}
</script>

<style scoped lang="scss">
.game-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: var(--border-radius);
  text-decoration: none;
  transition: border-color 0.2s, background 0.2s;

  &:hover {
    background: var(--bg-hover);
    border-color: rgba(99, 102, 241, 0.3);
  }
}

.game-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.game-type {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  color: #a78bfa;
  background: rgba(167, 139, 250, 0.12);
}

.game-status {
  font-size: 11px;
  font-weight: 600;

  &--open {
    color: var(--color-success);
  }

  &--closed {
    color: var(--text-secondary);
  }
}

.game-name {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.game-meta,
.game-limits {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  font-size: 12px;
  color: var(--text-secondary);
}
</style>
