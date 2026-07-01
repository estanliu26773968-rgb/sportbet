<template>
  <uni-popup ref="popupRef" type="bottom" background-color="#161625" @change="onPopupChange">
    <view class="bet-slip">
      <view class="slip-header">
        <text class="slip-title">投注单</text>
        <text class="slip-close" @click="close">×</text>
      </view>

      <view v-if="displaySelection" class="slip-body">
        <text class="match-title">{{ matchTitle }}</text>
        <text class="market">{{ displaySelection.marketTypeDesc || displaySelection.marketType }}</text>
        <text class="pick">
          {{ displaySelection.selectionDesc || displaySelection.selection }}
          <text class="odds">@ {{ formatOdds(displaySelection.odds) }}</text>
        </text>

        <view class="field">
          <text class="field-label">投注金额</text>
          <uni-easyinput v-model="stakeInput" type="digit" placeholder="请输入金额" />
        </view>

        <view class="quick-stakes">
          <button
            v-for="amount in quickStakes"
            :key="amount"
            size="mini"
            class="quick-btn"
            @click="stakeInput = String(amount)"
          >
            {{ amount }}
          </button>
        </view>

        <view class="summary">
          <view class="summary-row">
            <text>预计可赢</text>
            <text class="win">{{ formatMoney(potentialWin) }}</text>
          </view>
          <view class="summary-row">
            <text>可用余额</text>
            <text>{{ formatMoney(walletStore.availableBalance) }}</text>
          </view>
        </view>

        <button class="btn-submit" :loading="submitting" @click="handleSubmit">确认下注</button>
      </view>

      <view v-else class="slip-empty">
        <text>请选择盘口</text>
      </view>
    </view>
  </uni-popup>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import {
  sportsbookApi,
  useOddsStore,
  useWalletStore,
  formatMoney,
  getPlatform,
} from '@sportbet/shared'

const props = defineProps({
  match: { type: Object, default: null },
  selectionOddsId: { type: [Number, String], default: null },
  modelValue: { type: Boolean, default: false },
})

const emit = defineEmits(['update:modelValue', 'success', 'clear'])

const popupRef = ref()
const walletStore = useWalletStore()
const oddsStore = useOddsStore()
const { oddsMap } = storeToRefs(oddsStore)

const stakeInput = ref('10')
const submitting = ref(false)
const quickStakes = [10, 20, 50, 100]

const displaySelection = computed(() => {
  if (!props.selectionOddsId) return null
  void oddsMap.value
  return oddsStore.toSelectionShape(props.selectionOddsId)
})

const stake = computed(() => Number(stakeInput.value) || 0)

const matchTitle = computed(() => {
  if (!props.match) return ''
  return `${props.match.homeTeam} vs ${props.match.awayTeam}`
})

const potentialWin = computed(() => {
  if (!displaySelection.value?.odds || !stake.value) return 0
  return Number((stake.value * displaySelection.value.odds).toFixed(2))
})

watch(() => props.modelValue, (open) => {
  if (open) {
    popupRef.value?.open()
  } else {
    popupRef.value?.close()
  }
})

watch(() => props.selectionOddsId, () => {
  stakeInput.value = '10'
})

function onPopupChange(event) {
  emit('update:modelValue', event.show)
}

function close() {
  emit('update:modelValue', false)
}

function formatOdds(value) {
  if (value == null) return '—'
  return Number(value).toFixed(2)
}

function genIdempotentKey() {
  return `SB_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`
}

function resolveBetType() {
  if (props.match?.matchStatus === 1) return 'LIVE'
  return 'PRE_MATCH'
}

async function fetchAuthoritativeOdd(oddsId) {
  if (!props.match?.matchId) return null
  const response = await sportsbookApi.getOdds(props.match.matchId)
  const list = response.data.data ?? []
  const apiOdd = list.find((item) => item.oddsId === oddsId)
  if (apiOdd) {
    oddsStore.mergeApiOdd(apiOdd)
  }
  return apiOdd || null
}

async function handleSubmit() {
  if (!props.selectionOddsId || !props.match?.matchId) return
  if (!stake.value || stake.value < 1) {
    getPlatform().toast('请输入有效投注金额')
    return
  }

  submitting.value = true
  try {
    const apiOdd = await fetchAuthoritativeOdd(props.selectionOddsId)
    if (!apiOdd) {
      getPlatform().toast('盘口已失效，请重新选择')
      return
    }
    if (apiOdd.status !== 0 && apiOdd.status !== undefined) {
      getPlatform().toast('当前盘口不可投注')
      return
    }

    const response = await sportsbookApi.placeBet({
      betType: resolveBetType(),
      totalStake: stake.value,
      selections: [{
        oddsId: apiOdd.oddsId,
        oddsValue: apiOdd.odds,
        oddsVersion: apiOdd.version,
      }],
      idempotentKey: genIdempotentKey(),
    })
    const result = response.data.data
    getPlatform().toast(`下注成功 ${result.orderNo}`, 'success')
    await walletStore.fetchFiatBalance()
    emit('success', result)
    emit('clear')
    close()
  } catch {
    // request handles errors
  } finally {
    submitting.value = false
  }
}

defineExpose({ open: () => popupRef.value?.open(), close })
</script>

<style scoped lang="scss">
.bet-slip {
  padding: 32rpx;
  padding-bottom: calc(32rpx + env(safe-area-inset-bottom));
  border-radius: 24rpx 24rpx 0 0;
  background: var(--bg-card);
  max-height: 80vh;
}

.slip-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24rpx;
}

.slip-title {
  font-size: 34rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.slip-close {
  font-size: 48rpx;
  color: var(--text-secondary);
  line-height: 1;
}

.match-title {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 8rpx;
}

.market,
.pick {
  display: block;
  font-size: 26rpx;
  color: var(--text-secondary);
  margin-bottom: 8rpx;
}

.odds {
  color: var(--color-primary);
  font-weight: 700;
  margin-left: 8rpx;
}

.field {
  margin-top: 24rpx;
}

.field-label {
  display: block;
  font-size: 26rpx;
  color: var(--text-secondary);
  margin-bottom: 12rpx;
}

.quick-stakes {
  display: flex;
  gap: 16rpx;
  margin-top: 16rpx;
  flex-wrap: wrap;
}

.quick-btn {
  background: var(--bg-elevated);
  color: var(--text-primary);
  border: 1px solid var(--border-color);
  font-size: 24rpx;
}

.summary {
  margin-top: 24rpx;
  padding: 20rpx;
  background: var(--bg-elevated);
  border-radius: 12rpx;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  font-size: 26rpx;
  color: var(--text-secondary);
  margin-bottom: 8rpx;

  &:last-child {
    margin-bottom: 0;
  }
}

.win {
  color: var(--color-primary);
  font-weight: 700;
}

.btn-submit {
  margin-top: 24rpx;
  background: var(--color-primary);
  color: #0d0d18;
  border: none;
  border-radius: 12rpx;
  font-weight: 600;
}

.slip-empty {
  text-align: center;
  padding: 60rpx;
  color: var(--text-secondary);
}
</style>
