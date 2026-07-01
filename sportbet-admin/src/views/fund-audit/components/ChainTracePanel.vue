<template>
  <div>
    <el-form inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="订单号" required>
        <el-input
          v-model="orderNo"
          placeholder="输入业务单号 / 订单号"
          clearable
          style="width: 320px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">追踪链路</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-empty v-if="!traceResult && !loading && searched" description="未找到与该订单号关联的资金记录" />

    <div v-if="traceResult" v-loading="loading" class="trace-result">
      <el-descriptions title="订单信息" :column="3" border class="summary-desc">
        <el-descriptions-item label="订单号">{{ traceResult.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="订单类型">
          {{ traceResult.orderTypeDesc || traceResult.orderType || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="用户ID">{{ traceResult.userId || '—' }}</el-descriptions-item>
      </el-descriptions>

      <div v-if="orderDetailEntries.length" class="order-detail">
        <h4 class="sub-title">订单详情</h4>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item
            v-for="item in orderDetailEntries"
            :key="item.key"
            :label="item.key"
          >
            {{ formatDetailValue(item.value) }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <h4 class="sub-title">账变流水（{{ traceResult.ledgers?.length || 0 }} 条）</h4>
      <el-table :data="traceResult.ledgers || []" stripe border>
        <el-table-column prop="ledgerNo" label="流水号" min-width="170" show-overflow-tooltip />
        <el-table-column prop="bizType" label="账变类型" min-width="130">
          <template #default="{ row }">{{ getLedgerBizTypeLabel(row.bizType) }}</template>
        </el-table-column>
        <el-table-column prop="direction" label="方向" width="80">
          <template #default="{ row }">{{ getLedgerDirectionLabel(row.direction) }}</template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" min-width="120">
          <template #default="{ row }">
            {{ formatMoney(row.amount, resolveLedgerCurrency(row.bizType)) }}
          </template>
        </el-table-column>
        <el-table-column label="可用余额变化" min-width="200">
          <template #default="{ row }">
            {{ formatMoney(row.beforeAvailable, resolveLedgerCurrency(row.bizType)) }}
            →
            {{ formatMoney(row.afterAvailable, resolveLedgerCurrency(row.bizType)) }}
          </template>
        </el-table-column>
        <el-table-column label="冻结余额变化" min-width="200">
          <template #default="{ row }">
            {{ formatMoney(row.beforeFrozen, resolveLedgerCurrency(row.bizType)) }}
            →
            {{ formatMoney(row.afterFrozen, resolveLedgerCurrency(row.bizType)) }}
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <h4 class="sub-title">完整链路</h4>
      <el-timeline v-if="traceResult.ledgers?.length">
        <el-timeline-item
          v-for="(row, index) in traceResult.ledgers"
          :key="row.ledgerNo"
          :timestamp="formatDateTime(row.createdAt)"
          placement="top"
        >
          <div class="chain-step">
            <span class="step-index">#{{ index + 1 }}</span>
            <el-tag size="small">{{ getLedgerBizTypeLabel(row.bizType) }}</el-tag>
            <span>{{ getLedgerDirectionLabel(row.direction) }}</span>
            <strong>{{ formatMoney(row.amount, resolveLedgerCurrency(row.bizType)) }}</strong>
            <span class="balance-change">
              可用 {{ formatMoney(row.beforeAvailable) }} → {{ formatMoney(row.afterAvailable) }}，
              冻结 {{ formatMoney(row.beforeFrozen) }} → {{ formatMoney(row.afterFrozen) }}
            </span>
          </div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="该订单暂无账变流水" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as fundAuditApi from '@/api/fundAudit'
import {
  getLedgerBizTypeLabel,
  getLedgerDirectionLabel,
  resolveLedgerCurrency,
} from '@/constants/ledgerBizType'
import { formatDateTime, formatMoney } from '@/utils/format'

const route = useRoute()
const loading = ref(false)
const searched = ref(false)
const orderNo = ref('')
const traceResult = ref(null)

const orderDetailEntries = computed(() => {
  const detail = traceResult.value?.orderDetail
  if (!detail) return []
  return Object.entries(detail).map(([key, value]) => ({ key, value }))
})

function formatDetailValue(value) {
  if (value == null || value === '') return '—'
  if (typeof value === 'string' && value.includes('T')) {
    return formatDateTime(value)
  }
  return String(value)
}

async function handleSearch() {
  const trimmed = orderNo.value.trim()
  if (!trimmed) {
    ElMessage.warning('请输入订单号')
    return
  }
  loading.value = true
  searched.value = true
  try {
    const res = await fundAuditApi.traceFundChain(trimmed)
    traceResult.value = res.data.data
  } catch (error) {
    traceResult.value = null
    ElMessage.error(error?.message || '追踪失败')
  } finally {
    loading.value = false
  }
}

function handleReset() {
  orderNo.value = ''
  traceResult.value = null
  searched.value = false
}

watch(
  () => route.query.orderNo,
  (value) => {
    if (value) {
      orderNo.value = String(value)
      handleSearch()
    }
  },
  { immediate: true },
)

onMounted(() => {
  if (route.query.orderNo) {
    orderNo.value = String(route.query.orderNo)
    handleSearch()
  }
})
</script>

<style scoped lang="scss">
.trace-result {
  margin-top: 8px;
}

.sub-title {
  margin: 20px 0 12px;
  font-size: 15px;
  font-weight: 600;
}

.order-detail {
  margin-top: 16px;
}

.chain-step {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.step-index {
  color: var(--text-secondary);
  font-size: 12px;
}

.balance-change {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
