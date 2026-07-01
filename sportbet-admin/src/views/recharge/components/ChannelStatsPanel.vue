<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="时间范围">
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始"
          end-placeholder="结束"
          value-format="YYYY-MM-DDTHH:mm:ss"
          style="width: 360px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div v-if="summary" class="summary-cards">
      <div class="summary-card">
        <span class="label">渠道数</span>
        <span class="value">{{ summary.channelCount }}</span>
      </div>
      <div class="summary-card">
        <span class="label">总订单</span>
        <span class="value">{{ summary.orderCount }}</span>
      </div>
      <div class="summary-card">
        <span class="label">成功订单</span>
        <span class="value success">{{ summary.successCount }}</span>
      </div>
      <div class="summary-card">
        <span class="label">成功金额</span>
        <span class="value success">{{ formatMoney(summary.successAmount) }}</span>
      </div>
      <div class="summary-card">
        <span class="label">手续费</span>
        <span class="value">{{ formatMoney(summary.successFee) }}</span>
      </div>
    </div>

    <div class="table-toolbar">
      <span class="total-text">共 {{ records.length }} 个渠道</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border show-summary :summary-method="getSummaries">
      <el-table-column prop="channelName" label="渠道名称" min-width="120" />
      <el-table-column prop="channelCode" label="渠道编码" min-width="110" />
      <el-table-column prop="channelTypeDesc" label="类型" width="100" />
      <el-table-column prop="direction" label="方向" width="80" />
      <el-table-column prop="feeRate" label="费率" width="90">
        <template #default="{ row }">
          {{ formatRate(row.feeRate) }}
        </template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.statusDesc }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderCount" label="订单数" width="90" />
      <el-table-column prop="successCount" label="成功数" width="90" />
      <el-table-column prop="failCount" label="失败数" width="90" />
      <el-table-column prop="pendingCount" label="进行中" width="90" />
      <el-table-column prop="totalAmount" label="申请金额" min-width="120">
        <template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template>
      </el-table-column>
      <el-table-column prop="successAmount" label="成功金额" min-width="120">
        <template #default="{ row }">{{ formatMoney(row.successAmount) }}</template>
      </el-table-column>
      <el-table-column prop="successFee" label="手续费" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.successFee) }}</template>
      </el-table-column>
      <el-table-column prop="successRate" label="成功率" width="90">
        <template #default="{ row }">{{ formatRate(row.successRate, true) }}</template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import * as paymentApi from '@/api/payment'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const timeRange = ref(null)

const query = reactive({})

const summary = computed(() => {
  if (!records.value.length) {
    return null
  }
  return records.value.reduce(
    (acc, row) => ({
      channelCount: acc.channelCount + 1,
      orderCount: acc.orderCount + Number(row.orderCount || 0),
      successCount: acc.successCount + Number(row.successCount || 0),
      successAmount: acc.successAmount + Number(row.successAmount || 0),
      successFee: acc.successFee + Number(row.successFee || 0),
    }),
    { channelCount: 0, orderCount: 0, successCount: 0, successAmount: 0, successFee: 0 },
  )
})

function buildParams() {
  const params = {}
  if (timeRange.value?.[0]) {
    params.startTime = timeRange.value[0]
  }
  if (timeRange.value?.[1]) {
    params.endTime = timeRange.value[1]
  }
  return params
}

function formatRate(value, isPercent = false) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  const num = Number(value)
  if (Number.isNaN(num)) {
    return '—'
  }
  return isPercent ? `${num.toFixed(2)}%` : `${(num * 100).toFixed(2)}%`
}

function getSummaries({ columns, data }) {
  const sums = []
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = '合计'
      return
    }
    const prop = column.property
    if (['orderCount', 'successCount', 'failCount', 'pendingCount'].includes(prop)) {
      sums[index] = data.reduce((total, row) => total + Number(row[prop] || 0), 0)
      return
    }
    if (['totalAmount', 'successAmount', 'successFee'].includes(prop)) {
      const total = data.reduce((sum, row) => sum + Number(row[prop] || 0), 0)
      sums[index] = formatMoney(total)
      return
    }
    if (prop === 'successRate') {
      const orderCount = data.reduce((sum, row) => sum + Number(row.orderCount || 0), 0)
      const successCount = data.reduce((sum, row) => sum + Number(row.successCount || 0), 0)
      sums[index] = orderCount > 0 ? `${((successCount / orderCount) * 100).toFixed(2)}%` : '0.00%'
      return
    }
    sums[index] = ''
  })
  return sums
}

async function fetchList() {
  loading.value = true
  try {
    const res = await paymentApi.listChannelStats(buildParams())
    records.value = res.data.data ?? []
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  fetchList()
}

function handleReset() {
  timeRange.value = null
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.summary-cards {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}

.summary-card {
  min-width: 140px;
  padding: 12px 16px;
  border-radius: 8px;
  background: var(--bg-secondary, rgba(255, 255, 255, 0.04));
  border: 1px solid var(--border-color, rgba(255, 255, 255, 0.08));

  .label {
    display: block;
    margin-bottom: 6px;
    color: var(--text-secondary);
    font-size: 12px;
  }

  .value {
    font-size: 20px;
    font-weight: 600;

    &.success {
      color: var(--color-success);
    }
  }
}

.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
