<template>
  <div class="ledger-table">
    <div class="ledger-header">
      <div class="ledger-header-main">
        <h3 class="panel-title">账变流水</h3>
        <el-tag
          v-if="scopeFilterLabel"
          closable
          size="small"
          type="info"
          @close="clearScopeFilter"
        >
          {{ scopeFilterLabel }}
        </el-tag>
      </div>
      <el-select
        v-model="bizType"
        clearable
        placeholder="全部类型"
        size="small"
        class="biz-filter"
        @change="handleFilterChange"
      >
        <el-option
          v-for="item in bizTypeOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
    </div>

    <div ref="bodyRef" class="ledger-body">
      <el-table
        v-loading="loading"
        :data="records"
        :height="tableHeight"
        stripe
        class="ledger-el-table"
      >
        <el-table-column prop="createdAt" label="时间" min-width="150">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column prop="bizType" label="类型" min-width="110">
          <template #default="{ row }">
            {{ bizTypeLabel(row.bizType) }}
          </template>
        </el-table-column>
        <el-table-column prop="direction" label="方向" width="80">
          <template #default="{ row }">
            <span :class="directionClass(row.direction)">
              {{ directionLabel(row.direction) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" min-width="110" align="right">
          <template #default="{ row }">
            <span :class="directionClass(row.direction)">
              {{ formatSignedAmount(row) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="afterAvailable" label="可用余额" min-width="110" align="right">
          <template #default="{ row }">
            {{ formatLedgerBalance(row) }}
          </template>
        </el-table-column>
        <el-table-column prop="bizOrderNo" label="业务单号" min-width="160" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
      </el-table>
    </div>

    <div class="ledger-footer">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        small
        @current-change="loadLedger"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import dayjs from 'dayjs'
import * as walletApi from '@/api/wallet'
import { useUserStore } from '@/stores/user'
import { formatMoney } from '@/utils/format'
import { resolveUserId } from '@/utils/userId'

const userStore = useUserStore()

const bodyRef = ref(null)
const records = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const bizType = ref('')
const scopeFilter = ref(null)
const loading = ref(false)
const tableHeight = ref(320)

let resizeObserver = null

const bizTypeOptions = [
  { value: 'RECHARGE', label: '充值' },
  { value: 'USDT_RECHARGE', label: 'USDT 充值' },
  { value: 'WITHDRAW', label: '提现' },
  { value: 'USDT_WITHDRAW', label: 'USDT 提现' },
  { value: 'SPORT_BET', label: '体育下注' },
  { value: 'SPORT_SETTLE', label: '体育结算' },
  { value: 'CASINO_BET', label: '娱乐场下注' },
  { value: 'CASINO_SETTLE', label: '娱乐场结算' },
  { value: 'ACTIVITY_REWARD', label: '活动奖励' },
]

const BIZ_TYPE_LABELS = Object.fromEntries(
  bizTypeOptions.map((item) => [item.value, item.label]),
)

const scopeFilterLabel = computed(() => {
  const filter = scopeFilter.value
  if (!filter) {
    return ''
  }
  const accountLabel = filter.account === 'USDT' ? 'USDT' : '法币 CNY'
  if (filter.kind === 'frozen') {
    return `${accountLabel} · 冻结相关`
  }
  if (filter.kind === 'chain' && filter.chainType) {
    return `${filter.chainType} · 账变`
  }
  return `${accountLabel} · 全部账变`
})

function matchesScopeFilter(row) {
  const filter = scopeFilter.value
  if (!filter) {
    return true
  }

  const isUsdt = row.bizType?.includes('USDT')
  if (filter.account === 'USDT' && !isUsdt) {
    return false
  }
  if (filter.account === 'FIAT' && isUsdt) {
    return false
  }

  if (filter.kind === 'frozen') {
    return row.direction === 'FREEZE' || row.direction === 'UNFREEZE'
  }

  if (filter.kind === 'chain' && filter.chainType) {
    const chainHint = filter.chainType.toLowerCase()
    return row.remark?.toLowerCase().includes(chainHint)
      || row.bizOrderNo?.toLowerCase().includes(chainHint)
  }

  return true
}

function applyScopeFilter(filter) {
  scopeFilter.value = filter
  page.value = 1
  loadLedger()
}

function clearScopeFilter() {
  scopeFilter.value = null
  page.value = 1
  loadLedger()
}

function bizTypeLabel(value) {
  return BIZ_TYPE_LABELS[value] || value || '—'
}

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

function directionLabel(direction) {
  if (direction === 'IN' || direction === 'CREDIT') return '收入'
  if (direction === 'OUT' || direction === 'DEBIT') return '支出'
  if (direction === 'FREEZE') return '冻结'
  if (direction === 'UNFREEZE') return '解冻'
  return direction || '—'
}

function directionClass(direction) {
  if (direction === 'IN' || direction === 'CREDIT') return 'amount--in'
  if (direction === 'OUT' || direction === 'DEBIT') return 'amount--out'
  return ''
}

function formatSignedAmount(row) {
  const currency = row.bizType?.includes('USDT') ? 'USDT' : 'CNY'
  const formatted = formatMoney(row.amount, currency === 'CNY' ? 'CNY' : 'USDT')
  if (row.direction === 'IN' || row.direction === 'CREDIT') {
    return `+${formatted}`
  }
  if (row.direction === 'OUT' || row.direction === 'DEBIT') {
    if (formatted.startsWith('¥')) {
      return formatted.replace('¥', '-¥')
    }
    return `-${formatted}`
  }
  if (row.direction === 'UNFREEZE') {
    return `+${formatted}`
  }
  if (row.direction === 'FREEZE') {
    if (formatted.startsWith('¥')) {
      return formatted.replace('¥', '-¥')
    }
    return `-${formatted}`
  }
  return formatted
}

function formatLedgerBalance(row) {
  const currency = row.bizType?.includes('USDT') ? 'USDT' : 'CNY'
  return formatMoney(row.afterAvailable, currency === 'CNY' ? 'CNY' : 'USDT')
}

function handleFilterChange() {
  page.value = 1
  loadLedger()
}

function handleSizeChange() {
  page.value = 1
  loadLedger()
}

function updateTableHeight() {
  if (!bodyRef.value) {
    return
  }
  const nextHeight = Math.floor(bodyRef.value.clientHeight)
  if (nextHeight > 120) {
    tableHeight.value = nextHeight
  }
}

function setupResizeObserver() {
  if (!bodyRef.value || typeof ResizeObserver === 'undefined') {
    updateTableHeight()
    return
  }
  resizeObserver = new ResizeObserver(() => {
    updateTableHeight()
  })
  resizeObserver.observe(bodyRef.value)
}

async function loadLedger() {
  const userId = resolveUserId(userStore.userId)
  if (!userId) {
    return
  }

  loading.value = true
  try {
    const params = {
      userId,
      page: page.value,
      size: pageSize.value,
    }
    if (bizType.value) {
      params.bizType = bizType.value
    }
    const response = await walletApi.queryLedger(params)
    const data = response.data.data
    const fetched = data?.records ?? []
    records.value = scopeFilter.value
      ? fetched.filter(matchesScopeFilter)
      : fetched
    total.value = scopeFilter.value
      ? records.value.length
      : (Number(data?.total) || 0)
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
    await nextTick()
    updateTableHeight()
  }
}

onMounted(async () => {
  setupResizeObserver()
  window.addEventListener('resize', updateTableHeight)
  await loadLedger()
  await nextTick()
  updateTableHeight()
})

onUnmounted(() => {
  window.removeEventListener('resize', updateTableHeight)
  resizeObserver?.disconnect()
  resizeObserver = null
})

defineExpose({
  reload: loadLedger,
  applyScopeFilter,
  clearScopeFilter,
})
</script>

<style scoped lang="scss">
.ledger-table {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 520px;
  padding: 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.ledger-header {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.ledger-header-main {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.panel-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.biz-filter {
  width: 140px;
}

.ledger-body {
  flex: 1;
  min-height: 240px;
  overflow: hidden;
}

.ledger-el-table {
  width: 100%;
}

.amount--in {
  color: var(--color-success);
  font-weight: 600;
}

.amount--out {
  color: var(--color-danger);
  font-weight: 600;
}

.ledger-footer {
  display: flex;
  flex-shrink: 0;
  justify-content: flex-end;
  padding-top: 12px;
  margin-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.ledger-footer :deep(.el-pagination) {
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.ledger-footer :deep(.el-pagination__total),
.ledger-footer :deep(.el-pagination__jump) {
  color: var(--text-secondary);
}

.ledger-footer :deep(.el-pagination.is-background .btn-prev),
.ledger-footer :deep(.el-pagination.is-background .btn-next),
.ledger-footer :deep(.el-pagination.is-background .el-pager li) {
  background: var(--bg-elevated);
  color: var(--text-primary);
}
</style>
