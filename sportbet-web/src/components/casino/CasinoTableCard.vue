<template>
  <article class="table-card">
    <div class="table-card__header">
      <span class="table-card__type">{{ gameTypeLabel }}</span>
      <span class="table-card__status" :class="statusClass">{{ statusText }}</span>
    </div>

    <h3 class="table-card__name">{{ table.tableName || table.tableCode }}</h3>

    <div class="table-card__meta">
      <span v-if="table.dealerName">荷官 {{ table.dealerName }}</span>
      <span v-if="table.onlinePlayers != null">{{ table.onlinePlayers }} 人在线</span>
    </div>

    <div class="table-card__limits">
      限红 {{ formatAmount(table.minBet) }} - {{ formatAmount(table.maxBet) }}
    </div>

    <div v-if="showRoadmap && table.currentRoundNo" class="table-card__road">
      当前局号 {{ table.currentRoundNo }}
      <span v-if="table.roundStatus"> · {{ table.roundStatus }}</span>
    </div>

    <el-button
      type="primary"
      class="table-card__action"
      :loading="entering"
      :disabled="table.status !== 1"
      @click="$emit('enter', table)"
    >
      进入桌台
    </el-button>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { getGameTypeLabel } from '@/constants/casino'
import { formatMoney } from '@/utils/format'

const props = defineProps({
  table: {
    type: Object,
    required: true,
  },
  showRoadmap: {
    type: Boolean,
    default: false,
  },
  entering: {
    type: Boolean,
    default: false,
  },
})

defineEmits(['enter'])

const gameTypeLabel = computed(() => getGameTypeLabel(props.table.gameType))

const statusText = computed(() => {
  return props.table.statusDesc || (props.table.status === 1 ? '开放' : '维护中')
})

const statusClass = computed(() => {
  return props.table.status === 1 ? 'is-open' : 'is-closed'
})

function formatAmount(value) {
  if (value == null) return '—'
  return formatMoney(value)
}
</script>

<style scoped lang="scss">
.table-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 16px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 2px);
  transition: border-color 0.2s, transform 0.15s;

  &:hover {
    border-color: rgba(0, 231, 1, 0.25);
    transform: translateY(-2px);
  }
}

.table-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.table-card__type {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;
  color: #a78bfa;
  background: rgba(167, 139, 250, 0.12);
}

.table-card__status {
  font-size: 11px;
  font-weight: 600;

  &.is-open {
    color: var(--color-success);
  }

  &.is-closed {
    color: var(--text-secondary);
  }
}

.table-card__name {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
}

.table-card__meta,
.table-card__limits,
.table-card__road {
  font-size: 12px;
  color: var(--text-secondary);
}

.table-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
}

.table-card__action {
  margin-top: 4px;
  width: 100%;
}
</style>
