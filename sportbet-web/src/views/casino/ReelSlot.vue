<template>
  <div class="reel-slot-page">
    <header class="page-header">
      <el-button text @click="router.push('/casino/slots')">← 返回大厅</el-button>
      <div>
        <h1 class="page-title">SportBet Classic 3×3</h1>
        <p class="page-desc">服务端 RNG · 结果来自 /api/slot/reel/spin</p>
      </div>
      <span class="state-pill" :class="`state-pill--${uiState.toLowerCase()}`">{{ stateLabel }}</span>
    </header>

    <section class="play-panel">
      <SlotReelMachine
        :reel-count="3"
        :row-count="3"
        :ui-state="uiState"
        :final-grid="finalGrid"
        :payline-hits="paylineHits"
        :scatter-count="scatterCount"
        :wild-count="wildCount"
      />

      <div class="bet-panel">
        <el-form label-position="top">
          <el-form-item label="下注金额">
            <el-input-number
              v-model="betAmount"
              :min="1"
              :max="10000"
              :precision="2"
              :step="10"
              :disabled="isBusy"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-form>

        <el-button
          type="primary"
          class="spin-btn"
          :loading="uiState === REEL_SLOT_STATES.SPINNING"
          :disabled="isBusy"
          @click="handleSpin"
        >
          {{ spinButtonLabel }}
        </el-button>
      </div>

      <div v-if="lastResult" class="result-panel">
        <div class="result-row"><span>订单</span><strong>{{ lastResult.orderNo }}</strong></div>
        <div class="result-row"><span>下注</span><strong>{{ formatMoney(lastResult.betAmount) }}</strong></div>
        <div class="result-row"><span>倍率</span><strong>×{{ lastResult.totalMultiplier }}</strong></div>
        <div class="result-row"><span>派彩</span><strong class="win-amount">{{ formatMoney(lastResult.winAmount) }}</strong></div>
        <div class="result-row"><span>状态</span><strong>{{ lastResult.statusDesc }} / {{ lastResult.settleStatusDesc }}</strong></div>

        <div v-if="paylineHits.length" class="payline-list">
          <h3>命中线路</h3>
          <div v-for="hit in paylineHits" :key="`${hit.paylineIndex}-${hit.symbolCode}`" class="payline-item">
            <span>线 {{ hit.paylineIndex > 0 ? hit.paylineIndex : 'SCATTER' }}</span>
            <span>{{ hit.symbolCode }} ×{{ hit.matchCount }}</span>
            <span>×{{ hit.multiplier }}</span>
            <span>{{ formatMoney(hit.payoutAmount) }}</span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as slotApi from '@/api/slot'
import SlotReelMachine from '@/components/casino/SlotReelMachine.vue'
import { REEL_SLOT_STATES } from '@/constants/reelSlot'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const walletStore = useWalletStore()

const uiState = ref(REEL_SLOT_STATES.IDLE)
const betAmount = ref(100)
const lastResult = ref(null)
const finalGrid = ref([])
const paylineHits = ref([])
const scatterCount = ref(0)
const wildCount = ref(0)

const isBusy = computed(() =>
  uiState.value === REEL_SLOT_STATES.SPINNING || uiState.value === REEL_SLOT_STATES.STOPPING,
)

const stateLabel = computed(() => {
  const map = {
    [REEL_SLOT_STATES.IDLE]: '就绪',
    [REEL_SLOT_STATES.SPINNING]: 'SPINNING',
    [REEL_SLOT_STATES.STOPPING]: 'STOPPING',
    [REEL_SLOT_STATES.SETTLED]: 'SETTLED',
  }
  return map[uiState.value] || uiState.value
})

const spinButtonLabel = computed(() => {
  if (uiState.value === REEL_SLOT_STATES.SPINNING) return '转动中…'
  if (uiState.value === REEL_SLOT_STATES.STOPPING) return '停轴中…'
  return 'SPIN'
})

async function handleSpin() {
  if (isBusy.value) return

  uiState.value = REEL_SLOT_STATES.SPINNING
  lastResult.value = null

  try {
    const response = await slotApi.reelSpin({
      gameType: 'CLASSIC_3X3',
      betAmount: betAmount.value,
      idempotentKey: `web_reel_${Date.now()}`,
    })
    const data = response.data.data
    if (!data?.orderNo?.startsWith('SL')) {
      throw new Error('无效订单号')
    }
    if (!data.reelGrid?.length) {
      throw new Error('缺少转轴矩阵')
    }

    finalGrid.value = data.reelGrid
    paylineHits.value = data.paylineHits || []
    scatterCount.value = data.scatterCount || 0
    wildCount.value = data.wildCount || 0
    lastResult.value = data

    uiState.value = REEL_SLOT_STATES.STOPPING
    await wait(3 * 520 + 200)
    uiState.value = REEL_SLOT_STATES.SETTLED

    await walletStore.fetchBalance()
    ElMessage.success(data.settleStatus === 'WIN' ? '恭喜中奖！' : '已结算')
  } catch (err) {
    uiState.value = REEL_SLOT_STATES.IDLE
    ElMessage.error(err?.response?.data?.message || err?.message || 'Spin 失败')
  }
}

function wait(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';

.reel-slot-page {
  max-width: 520px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 20px;
}

.state-pill {
  align-self: flex-start;
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;

  &--spinning { background: rgba(255, 180, 0, 0.2); color: #ffb400; }
  &--stopping { background: rgba(100, 160, 255, 0.2); color: #7eb6ff; }
  &--settled { background: rgba(0, 231, 1, 0.15); color: #00e701; }
  &--idle { background: rgba(255, 255, 255, 0.08); color: var(--text-secondary); }
}

.play-panel {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.bet-panel {
  padding: 16px;
  border-radius: var(--border-radius);
  background: var(--bg-elevated);
}

.spin-btn {
  width: 100%;
  margin-top: 8px;
}

.result-panel {
  padding: 16px;
  border-radius: var(--border-radius);
  background: rgba(0, 231, 1, 0.06);
  font-size: 13px;
}

.result-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 4px 0;
  color: var(--text-secondary);

  strong {
    color: var(--text-primary);
    word-break: break-all;
    text-align: right;
  }
}

.win-amount {
  color: #00e701 !important;
}

.payline-list {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);

  h3 {
    margin: 0 0 8px;
    font-size: 13px;
  }
}

.payline-item {
  display: grid;
  grid-template-columns: 1fr 1fr 0.6fr 1fr;
  gap: 6px;
  font-size: 12px;
  padding: 4px 0;
  color: var(--text-secondary);
}
</style>
