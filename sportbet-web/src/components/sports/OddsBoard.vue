<template>
  <div class="odds-board">
    <div v-if="match" class="match-banner" :class="{ 'match-banner--live': isLive }">
      <div v-if="isLive" class="live-strip">
        <span class="live-dot" />
        <span class="live-label">滚球投注</span>
        <span class="live-hint">盘口实时更新</span>
      </div>
      <div class="banner-teams">
        <span>{{ match.homeTeam }}</span>
        <span class="banner-vs">
          <template v-if="showScore">{{ match.homeScore }} : {{ match.awayScore }}</template>
          <template v-else>VS</template>
        </span>
        <span>{{ match.awayTeam }}</span>
      </div>
      <p class="banner-meta">
        {{ match.leagueName }} · {{ statusDesc }}
      </p>
    </div>

    <div v-loading="loading" class="odds-content">
      <template v-if="groupedOdds.length">
        <section
          v-for="group in groupedOdds"
          :key="group.marketType"
          class="market-group"
        >
          <h4 class="market-title">
            {{ group.title }}
            <span v-if="isLive" class="market-live-tag">滚球</span>
          </h4>
          <div class="odds-row">
            <button
              v-for="odd in group.items"
              :key="odd.oddsId"
              class="odd-btn"
              :class="oddButtonClass(odd)"
              type="button"
              @click="$emit('select-odd', odd)"
            >
              <span class="odd-label">{{ oddLabel(odd) }}</span>
              <span
                :key="`${odd.oddsId}-${odd.flashToken || 0}-${odd.odds}`"
                class="odd-value"
                :class="valueFlashClass(odd)"
              >
                {{ formatOdds(odd.odds) }}
              </span>
              <span v-if="betMode === 'parlay' && parlayOddsIds.includes(odd.oddsId)" class="odd-parlay-mark">✓</span>
              <span v-if="odd.trend === 'up'" class="odd-trend odd-trend--up">↑</span>
              <span v-else-if="odd.trend === 'down'" class="odd-trend odd-trend--down">↓</span>
            </button>
          </div>
        </section>
      </template>
      <el-empty v-else-if="!loading" :description="emptyText" />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatMatchStatusDesc, isLiveMatch } from '@/utils/matchStatus'

const props = defineProps({
  match: {
    type: Object,
    default: null,
  },
  odds: {
    type: Array,
    default: () => [],
  },
  loading: {
    type: Boolean,
    default: false,
  },
  selectedOddsId: {
    type: [Number, String],
    default: null,
  },
  betMode: {
    type: String,
    default: 'single',
  },
  parlayOddsIds: {
    type: Array,
    default: () => [],
  },
})

defineEmits(['select-odd'])

const betMode = computed(() => props.betMode)
const parlayOddsIds = computed(() => props.parlayOddsIds)

const emptyText = computed(() => {
  return props.match ? '该赛事暂无开放盘口' : '请从左侧选择一场赛事'
})

const isLive = computed(() => isLiveMatch(props.match))

const statusDesc = computed(() => formatMatchStatusDesc(props.match))

const showScore = computed(() => {
  return isLive.value || props.match?.matchStatus === 2
})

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

function displayStatus(odd) {
  return odd.wsStatus ?? odd.status
}

function isOddSelected(odd) {
  if (props.betMode === 'parlay') {
    return props.parlayOddsIds.includes(odd.oddsId)
  }
  return props.selectedOddsId === odd.oddsId
}

function oddButtonClass(odd) {
  const display = displayStatus(odd)
  return {
    active: isOddSelected(odd),
    'odd-btn--parlay': props.betMode === 'parlay' && props.parlayOddsIds.includes(odd.oddsId),
    'odd-btn--suspended': display === 1,
    'odd-btn--closed': display === 2,
  }
}

function valueFlashClass(odd) {
  if (!odd.flashToken) {
    return ''
  }
  if (odd.trend === 'up') {
    return 'odd-value--flash-up'
  }
  if (odd.trend === 'down') {
    return 'odd-value--flash-down'
  }
  return ''
}

function oddLabel(odd) {
  if (odd.handicap != null && odd.handicap !== '') {
    return `${odd.selectionDesc || odd.selection} (${odd.handicap})`
  }
  return odd.selectionDesc || odd.selection || '选项'
}

function formatOdds(value) {
  if (value == null) return '—'
  return Number(value).toFixed(2)
}
</script>

<style scoped lang="scss">
.odds-board {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 480px;
  padding: 16px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.match-banner {
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);

  &--live {
    padding-top: 4px;
    border-bottom-color: rgba(0, 231, 1, 0.15);
  }
}

.live-strip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-bottom: 12px;
  padding: 8px 12px;
  border-radius: var(--border-radius);
  background: linear-gradient(90deg, rgba(0, 231, 1, 0.14), rgba(0, 231, 1, 0.06));
  border: 1px solid rgba(0, 231, 1, 0.28);
}

.live-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-success);
  animation: live-pulse 1.4s ease-in-out infinite;
}

.live-label {
  font-size: 14px;
  font-weight: 700;
  color: var(--color-success);
  letter-spacing: 0.04em;
}

.live-hint {
  font-size: 12px;
  color: var(--text-secondary);
}

@keyframes live-pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.45; transform: scale(0.85); }
}

.banner-teams {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
}

.banner-vs {
  font-size: 16px;
  color: var(--color-success);
  font-variant-numeric: tabular-nums;
}

.banner-meta {
  margin: 8px 0 0;
  text-align: center;
  font-size: 13px;
  color: var(--text-secondary);
}

.odds-content {
  flex: 1;
  min-height: 200px;
}

.market-group + .market-group {
  margin-top: 16px;
}

.market-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 10px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.market-live-tag {
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 700;
  color: var(--color-success);
  background: rgba(0, 231, 1, 0.12);
}

.odds-row {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 8px;
}

.odd-btn {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 12px 10px;
  background: var(--bg-elevated);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: var(--border-radius);
  cursor: pointer;
  transition: border-color 0.2s, background 0.2s;

  &:hover:not(.disabled) {
    border-color: rgba(0, 231, 1, 0.25);
    background: var(--bg-hover);
  }

  &.active {
    border-color: var(--color-success);
    background: rgba(0, 231, 1, 0.1);
  }

  &--parlay.active {
    box-shadow: inset 0 0 0 1px rgba(0, 231, 1, 0.35);
  }

  &.disabled {
    opacity: 0.45;
    cursor: not-allowed;
  }

  &--suspended {
    border-color: rgba(251, 191, 36, 0.35);
  }

  &--closed {
    opacity: 0.35;
  }
}

.odd-label {
  font-size: 12px;
  color: var(--text-secondary);
  text-align: center;
}

.odd-value {
  font-size: 16px;
  font-weight: 700;
  color: var(--color-success);
  font-variant-numeric: tabular-nums;
}

.odd-value--flash-up {
  animation: odds-flash-up 0.6s ease;
}

.odd-value--flash-down {
  animation: odds-flash-down 0.6s ease;
}

.odd-parlay-mark {
  position: absolute;
  top: 6px;
  left: 8px;
  font-size: 11px;
  font-weight: 700;
  color: var(--color-success);
}

.odd-trend {
  position: absolute;
  top: 6px;
  right: 8px;
  font-size: 11px;
  font-weight: 700;

  &--up {
    color: var(--color-success);
  }

  &--down {
    color: var(--color-danger);
  }
}

@keyframes odds-flash-up {
  0%,
  100% {
    color: var(--color-success);
    background: transparent;
  }

  50% {
    color: #1fff20;
    background: rgba(0, 231, 1, 0.2);
    border-radius: 4px;
  }
}

@keyframes odds-flash-down {
  0%,
  100% {
    color: var(--color-success);
    background: transparent;
  }

  50% {
    color: var(--color-danger);
    background: rgba(255, 68, 68, 0.2);
    border-radius: 4px;
  }
}
</style>
