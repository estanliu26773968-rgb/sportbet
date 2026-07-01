<template>
  <section v-if="visible" class="match-dev-panel">
    <header class="panel-head">
      <span class="panel-badge">DEV</span>
      <span class="panel-title">比赛模拟器</span>
      <span v-if="matchLabel" class="panel-match">{{ matchLabel }}</span>
    </header>

    <p v-if="!matchId" class="panel-hint">请先在左侧选择一场比赛</p>

    <template v-else>
      <div v-if="statusText" class="panel-status">
        当前：{{ statusText }}
        <span v-if="scoreText" class="panel-score">{{ scoreText }}</span>
      </div>

      <div class="score-row">
        <label>结束比分</label>
        <el-input-number v-model="homeScore" :min="0" :max="99" size="small" controls-position="right" />
        <span class="score-sep">:</span>
        <el-input-number v-model="awayScore" :min="0" :max="99" size="small" controls-position="right" />
      </div>

      <div class="panel-actions">
        <el-button size="small" :loading="loading === 'reset'" @click="run('reset')">
          重置
        </el-button>
        <el-button size="small" type="warning" :loading="loading === 'kickoff'" @click="run('kickoff')">
          开球
        </el-button>
        <el-button size="small" type="danger" :loading="loading === 'finish'" @click="run('finish')">
          结束并结算
        </el-button>
      </div>

      <p class="panel-tip">
        流程：前端下注 → 开球 → 结束（比分需与押项一致）→ 刷新订单/余额查看结算
      </p>
    </template>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as matchSimulatorApi from '@/api/matchSimulator'
import { formatMatchStatusDesc } from '@/utils/matchStatus'

const props = defineProps({
  matchId: {
    type: [Number, String],
    default: null,
  },
  match: {
    type: Object,
    default: null,
  },
})

const emit = defineEmits(['updated'])

const visible = import.meta.env.DEV
const loading = ref('')
const homeScore = ref(2)
const awayScore = ref(1)
const lastState = ref(null)

const matchLabel = computed(() => {
  if (!props.match) {
    return props.matchId ? `#${props.matchId}` : ''
  }
  return `${props.match.homeTeam} vs ${props.match.awayTeam}`
})

const statusText = computed(() => {
  const m = lastState.value?.match || props.match
  return m ? formatMatchStatusDesc(m) : null
})

const scoreText = computed(() => {
  const m = lastState.value?.match || props.match
  if (m?.homeScore == null) {
    return ''
  }
  return `${m.homeScore} - ${m.awayScore}`
})

watch(
  () => props.matchId,
  async (id) => {
    lastState.value = null
    if (!id || !visible) {
      return
    }
    try {
      lastState.value = await matchSimulatorApi.getSimulatorState(id)
    } catch {
      lastState.value = null
    }
  },
  { immediate: true },
)

function applyState(state, action) {
  lastState.value = state
  emit('updated', { state, action })
}

async function run(action) {
  if (!props.matchId) {
    return
  }
  loading.value = action
  try {
    let state
    if (action === 'reset') {
      state = await matchSimulatorApi.resetMatch(props.matchId)
      ElMessage.success('比赛已重置为未开始')
    } else if (action === 'kickoff') {
      state = await matchSimulatorApi.kickoffMatch(props.matchId, 0, 0)
      ElMessage.success('比赛已开球，可进行滚球投注')
    } else if (action === 'finish') {
      state = await matchSimulatorApi.finishMatch(
        props.matchId,
        homeScore.value,
        awayScore.value,
      )
      ElMessage.success('比赛已结束，结算处理中（约 3～5 秒）')
    }
    applyState(state, action)
  } finally {
    loading.value = ''
  }
}
</script>

<style scoped lang="scss">
.match-dev-panel {
  padding: 12px 16px;
  border: 1px dashed rgba(251, 191, 36, 0.45);
  border-radius: calc(var(--border-radius) + 2px);
  background: color-mix(in srgb, #fbbf24 8%, var(--bg-card));
}

.panel-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.panel-badge {
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 700;
  color: #1a1a1a;
  background: #fbbf24;
}

.panel-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.panel-match {
  font-size: 13px;
  color: var(--text-secondary);
}

.panel-hint,
.panel-tip {
  margin: 0;
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
}

.panel-status {
  margin-bottom: 10px;
  font-size: 13px;
  color: var(--text-primary);
}

.panel-score {
  margin-left: 8px;
  font-weight: 600;
  color: var(--color-success);
}

.score-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  font-size: 13px;
  color: var(--text-secondary);

  label {
    margin-right: 4px;
  }
}

.score-sep {
  font-weight: 700;
  color: var(--text-primary);
}

.panel-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}

.panel-tip {
  margin-top: 4px;
}
</style>
