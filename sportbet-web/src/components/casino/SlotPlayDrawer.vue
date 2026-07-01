<template>
  <el-drawer
    v-model="visible"
    :title="game?.gameName || '老虎机'"
    size="420px"
    destroy-on-close
    @closed="handleClosed"
  >
    <div v-if="session" class="slot-play">
      <div class="slot-play__info">
        <div class="info-row"><span>会话</span><strong>{{ session.sessionNo }}</strong></div>
        <div class="info-row"><span>免费旋转</span><strong>{{ session.freeSpinRemaining ?? 0 }}</strong></div>
        <div class="info-row"><span>过期时间</span><strong>{{ formatDateTime(session.expiredAt) }}</strong></div>
      </div>

      <el-form label-position="top">
        <el-form-item label="下注金额">
          <el-input-number
            v-model="betAmount"
            :min="minBet"
            :max="maxBet"
            :precision="2"
            :step="1"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>

      <el-button type="primary" class="spin-btn" :loading="spinning" @click="handleSpin">
        Spin
      </el-button>

      <div v-if="lastResult" class="spin-result">
        <div>Spin 编号：{{ lastResult.spinNo }}</div>
        <div>下注：{{ formatMoney(lastResult.betAmount) }}</div>
        <div>派彩：{{ formatMoney(lastResult.winAmount) }}</div>
        <div>状态：{{ lastResult.displayStatus || lastResult.statusDesc }}</div>
      </div>

      <DevPanel
        title="完整 Slot 界面开发中"
        description="当前已通过 OpenAPI 完成会话创建与 Spin 调用，完整转轴动画将在后续版本接入。"
      />
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as slotApi from '@/api/slot'
import DevPanel from '@/components/casino/DevPanel.vue'
import { useWalletStore } from '@/stores/wallet'
import { formatDateTime, formatMoney } from '@/utils/format'

const props = defineProps({
  modelValue: Boolean,
  game: Object,
  session: Object,
})

const emit = defineEmits(['update:modelValue', 'spun'])

const walletStore = useWalletStore()
const visible = ref(false)
const betAmount = ref(10)
const spinning = ref(false)
const lastResult = ref(null)

watch(
  () => props.modelValue,
  (value) => {
    visible.value = value
    if (value) {
      lastResult.value = null
      betAmount.value = Number(props.game?.minBet) || 10
    }
  },
  { immediate: true },
)

watch(visible, (value) => {
  emit('update:modelValue', value)
})

const minBet = computed(() => Number(props.game?.minBet) || 0.01)
const maxBet = computed(() => Number(props.game?.maxBet) || 999999)

async function handleSpin() {
  if (!props.session?.sessionId) {
    return
  }
  spinning.value = true
  try {
    const response = await slotApi.spin({
      sessionId: props.session.sessionId,
      betAmount: betAmount.value,
      idempotentKey: `web_spin_${Date.now()}`,
    })
    lastResult.value = response.data.data
    ElMessage.success('Spin 成功')
    await walletStore.fetchBalance()
    emit('spun', lastResult.value)
  } finally {
    spinning.value = false
  }
}

function handleClosed() {
  emit('update:modelValue', false)
}
</script>

<style scoped lang="scss">
.slot-play {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.slot-play__info {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px;
  border-radius: var(--border-radius);
  background: var(--bg-elevated);
}

.info-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: var(--text-secondary);

  strong {
    color: var(--text-primary);
  }
}

.spin-btn {
  width: 100%;
}

.spin-result {
  padding: 12px;
  border-radius: var(--border-radius);
  background: rgba(0, 231, 1, 0.08);
  font-size: 13px;
  color: var(--text-primary);
  line-height: 1.7;
}
</style>
