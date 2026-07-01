<template>
  <button
    class="sports-match-item"
    :class="{ active }"
    type="button"
    @click="$emit('select', match)"
  >
    <div class="match-header">
      <span class="league">{{ match.leagueName || '联赛' }}</span>
      <span class="status" :class="statusClass">{{ statusText }}</span>
    </div>

    <div class="match-teams">
      <span class="team">{{ match.homeTeam }}</span>
      <span class="score">{{ scoreText }}</span>
      <span class="team away">{{ match.awayTeam }}</span>
    </div>

    <div class="match-footer">
      <span class="sport-type">{{ sportLabel }}</span>
      <span v-if="match.startTime" class="start-time">{{ formattedTime }}</span>
    </div>
  </button>
</template>

<script setup>
import { computed } from 'vue'
import dayjs from 'dayjs'
import { formatMatchStatusDesc, isLiveMatch } from '@/utils/matchStatus'

const props = defineProps({
  match: {
    type: Object,
    required: true,
  },
  active: {
    type: Boolean,
    default: false,
  },
})

defineEmits(['select'])

const SPORT_LABELS = {
  FOOTBALL: '足球',
  BASKETBALL: '篮球',
}

const sportLabel = computed(() => SPORT_LABELS[props.match.sportType] || props.match.sportType || '体育')

const statusText = computed(() => formatMatchStatusDesc(props.match))

const statusClass = computed(() => {
  if (isLiveMatch(props.match)) return 'status--live'
  if (props.match.matchStatus === 2) return 'status--finished'
  return 'status--upcoming'
})

const scoreText = computed(() => {
  if (isLiveMatch(props.match) || props.match.matchStatus === 2) {
    return `${props.match.homeScore} : ${props.match.awayScore}`
  }
  return 'VS'
})

const formattedTime = computed(() => {
  if (!props.match.startTime) return ''
  return dayjs(props.match.startTime).format('MM-DD HH:mm')
})
</script>

<style scoped lang="scss">
.sports-match-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
  padding: 12px 14px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: var(--border-radius);
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;

  &:hover {
    background: var(--bg-hover);
  }

  &.active {
    border-color: rgba(0, 231, 1, 0.35);
    background: var(--bg-elevated);
    box-shadow: inset 3px 0 0 var(--color-success);
  }
}

.match-header,
.match-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.league {
  font-size: 12px;
  color: var(--text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status {
  flex-shrink: 0;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 600;

  &--live {
    color: var(--color-success);
    background: rgba(0, 231, 1, 0.12);
  }

  &--finished {
    color: var(--text-secondary);
    background: var(--bg-hover);
  }

  &--upcoming {
    color: #60a5fa;
    background: rgba(96, 165, 250, 0.12);
  }
}

.match-teams {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 8px;
}

.team {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  &.away {
    text-align: right;
  }
}

.score {
  font-size: 14px;
  font-weight: 700;
  color: var(--color-success);
}

.match-footer {
  font-size: 12px;
  color: var(--text-secondary);
}

.sport-type {
  padding: 2px 6px;
  border-radius: 4px;
  background: var(--bg-hover);
}
</style>
