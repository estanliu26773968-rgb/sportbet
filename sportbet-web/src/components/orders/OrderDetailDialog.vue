<template>
  <el-dialog
    :model-value="modelValue"
    :title="dialogTitle"
    width="560px"
    align-center
    @update:model-value="$emit('update:modelValue', $event)"
  >
    <div v-loading="loading" class="order-detail">
      <template v-if="order">
        <div class="detail-grid">
          <div class="detail-item">
            <span class="detail-label">订单号</span>
            <span class="detail-value">{{ order.orderNo }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">状态</span>
            <OrderStatusTag
              :status="order.status"
              :status-desc="order.statusDesc"
              :display-status="order.displayStatus"
            />
          </div>
          <div class="detail-item">
            <span class="detail-label">投注金额</span>
            <span class="detail-value">{{ formatMoney(order.totalStake ?? order.amount) }}</span>
          </div>
          <div class="detail-item">
            <span class="detail-label">下单时间</span>
            <span class="detail-value">{{ formatTime(order.createdAt) }}</span>
          </div>

          <template v-if="type === 'sports'">
            <div class="detail-item">
              <span class="detail-label">投注类型</span>
              <span class="detail-value">{{ order.betType }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">总赔率</span>
              <span class="detail-value">{{ formatOdds(order.totalOdds) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">预计可赢</span>
              <span class="detail-value">{{ formatMoney(order.potentialWin) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">实际派彩</span>
              <span class="detail-value">{{ formatMoney(order.actualWin) }}</span>
            </div>
          </template>

          <template v-else-if="type === 'lottery'">
            <div class="detail-item">
              <span class="detail-label">彩种</span>
              <span class="detail-value">{{ lotteryTypeLabel(order.lotteryType) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">期号</span>
              <span class="detail-value">{{ order.issueNo || '—' }}</span>
            </div>
            <div class="detail-item detail-item--full">
              <span class="detail-label">投注号码</span>
              <span class="detail-value">{{ formatBetNumbers(order.betNumbers) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">注数/倍数</span>
              <span class="detail-value">{{ order.betCount }} 注 × {{ order.multiple }} 倍</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">投注金额</span>
              <span class="detail-value">{{ formatMoney(order.amount) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">追号</span>
              <span class="detail-value">{{ order.chase ? order.chaseNo || '是' : '否' }}</span>
            </div>
            <div v-if="order.chaseRemaining != null" class="detail-item">
              <span class="detail-label">剩余期数</span>
              <span class="detail-value">{{ order.chaseRemaining }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">奖金</span>
              <span class="detail-value">{{ formatMoney(order.prizeAmount) }}</span>
            </div>
            <div v-if="order.drawNumbers" class="detail-item detail-item--full">
              <span class="detail-label">开奖号码</span>
              <span class="detail-value">{{ order.drawNumbers }}</span>
            </div>
          </template>

          <template v-else>
            <div class="detail-item">
              <span class="detail-label">桌台</span>
              <span class="detail-value">{{ order.tableName || order.tableId }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">游戏类型</span>
              <span class="detail-value">{{ gameTypeLabel(order.gameType) }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">局号</span>
              <span class="detail-value">{{ order.roundNo || '—' }}</span>
            </div>
            <div class="detail-item">
              <span class="detail-label">派彩金额</span>
              <span class="detail-value">{{ formatMoney(order.winAmount) }}</span>
            </div>
          </template>

          <div v-if="order.settleResult" class="detail-item detail-item--full">
            <span class="detail-label">结算结果</span>
            <span class="detail-value">{{ order.settleResult }}</span>
          </div>
          <div v-if="order.settledAt" class="detail-item">
            <span class="detail-label">结算时间</span>
            <span class="detail-value">{{ formatTime(order.settledAt) }}</span>
          </div>
        </div>

        <section v-if="type === 'sports' && order.details?.length" class="detail-section">
          <h4>投注明细</h4>
          <div
            v-for="detail in order.details"
            :key="detail.detailId"
            class="detail-card"
          >
            <p class="detail-match">{{ detail.homeTeam }} vs {{ detail.awayTeam }}</p>
            <p>{{ detail.marketType }} · {{ detail.selection }}
              <span v-if="detail.handicap != null">({{ detail.handicap }})</span>
            </p>
            <p>赔率 {{ formatOdds(detail.oddsValue) }} · 结果 {{ detail.result || '—' }}</p>
          </div>
        </section>

        <section v-if="type === 'casino' && order.betAreas?.length" class="detail-section">
          <h4>下注区域</h4>
          <div
            v-for="(area, index) in order.betAreas"
            :key="index"
            class="detail-card"
          >
            <p>{{ area.areaDesc || area.area }} · {{ formatMoney(area.amount) }}</p>
          </div>
        </section>
      </template>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import dayjs from 'dayjs'
import * as casinoApi from '@/api/casino'
import * as lotteryApi from '@/api/lottery'
import * as sportsbookApi from '@/api/sportsbook'
import OrderStatusTag from '@/components/orders/OrderStatusTag.vue'
import { formatBetNumbers, getLotteryTypeLabel } from '@/constants/lottery'
import { formatMoney } from '@/utils/format'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  type: {
    type: String,
    default: 'sports',
  },
  orderNo: {
    type: String,
    default: '',
  },
})

defineEmits(['update:modelValue'])

const loading = ref(false)
const order = ref(null)

const dialogTitle = computed(() => {
  if (props.type === 'sports') return '体育注单详情'
  if (props.type === 'lottery') return '彩票注单详情'
  return '娱乐场注单详情'
})

const GAME_TYPE_LABELS = {
  BACCARAT: '百家乐',
  DRAGON_TIGER: '龙虎',
  ROULETTE: '轮盘',
  SIC_BO: '骰宝',
}

function lotteryTypeLabel(value) {
  return getLotteryTypeLabel(value)
}

function gameTypeLabel(value) {
  return GAME_TYPE_LABELS[value] || value || '—'
}

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

function formatOdds(value) {
  if (value == null) return '—'
  return Number(value).toFixed(2)
}

async function loadDetail() {
  if (!props.orderNo) {
    order.value = null
    return
  }

  loading.value = true
  try {
    let response
    if (props.type === 'sports') {
      response = await sportsbookApi.getOrderDetail(props.orderNo)
    } else if (props.type === 'lottery') {
      response = await lotteryApi.getOrderDetail(props.orderNo)
    } else {
      response = await casinoApi.getOrderDetail(props.orderNo)
    }
    order.value = response.data.data
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

watch(
  () => [props.modelValue, props.orderNo, props.type],
  ([visible, orderNo]) => {
    if (visible && orderNo) {
      loadDetail()
    }
  },
)
</script>

<style scoped lang="scss">
.order-detail {
  min-height: 120px;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px 16px;
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 4px;

  &--full {
    grid-column: 1 / -1;
  }
}

.detail-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.detail-value {
  font-size: 14px;
  color: var(--text-primary);
  word-break: break-all;
}

.detail-section {
  margin-top: 20px;

  h4 {
    margin: 0 0 10px;
    font-size: 14px;
    color: var(--text-primary);
  }
}

.detail-card {
  padding: 10px 12px;
  margin-bottom: 8px;
  background: var(--bg-elevated);
  border-radius: var(--border-radius);

  p {
    margin: 0 0 4px;
    font-size: 13px;
    color: var(--text-secondary);

    &:last-child {
      margin-bottom: 0;
    }
  }
}

.detail-match {
  color: var(--text-primary) !important;
  font-weight: 600;
}
</style>
