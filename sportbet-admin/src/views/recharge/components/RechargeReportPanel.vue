<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="时间范围">
        <el-date-picker
          v-model="timeRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 280px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div v-if="summary" class="summary-cards">
      <div class="summary-card">
        <span class="label">法币成功笔数</span>
        <span class="value">{{ summary.fiatSuccessCount }}</span>
      </div>
      <div class="summary-card">
        <span class="label">法币成功金额</span>
        <span class="value success">{{ formatMoney(summary.fiatSuccessAmount) }}</span>
      </div>
      <div class="summary-card">
        <span class="label">USDT成功笔数</span>
        <span class="value">{{ summary.usdtSuccessCount }}</span>
      </div>
      <div class="summary-card">
        <span class="label">USDT成功金额</span>
        <span class="value success">{{ formatMoney(summary.usdtSuccessAmount, 'USDT') }}</span>
      </div>
    </div>

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 天</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="reportDate" label="日期" width="120" />
      <el-table-column label="法币充值" align="center">
        <el-table-column prop="fiatOrderCount" label="订单数" width="90" />
        <el-table-column prop="fiatSuccessCount" label="成功数" width="90" />
        <el-table-column prop="fiatOrderAmount" label="申请金额" min-width="120">
          <template #default="{ row }">{{ formatMoney(row.fiatOrderAmount) }}</template>
        </el-table-column>
        <el-table-column prop="fiatSuccessAmount" label="成功金额" min-width="120">
          <template #default="{ row }">{{ formatMoney(row.fiatSuccessAmount) }}</template>
        </el-table-column>
      </el-table-column>
      <el-table-column label="USDT充值" align="center">
        <el-table-column prop="usdtOrderCount" label="订单数" width="90" />
        <el-table-column prop="usdtSuccessCount" label="成功数" width="90" />
        <el-table-column prop="usdtOrderAmount" label="申请金额" min-width="120">
          <template #default="{ row }">{{ formatMoney(row.usdtOrderAmount, 'USDT') }}</template>
        </el-table-column>
        <el-table-column prop="usdtSuccessAmount" label="成功金额" min-width="120">
          <template #default="{ row }">{{ formatMoney(row.usdtSuccessAmount, 'USDT') }}</template>
        </el-table-column>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 31, 60]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="fetchList"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import * as paymentApi from '@/api/payment'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 20,
})

const summary = computed(() => {
  if (!records.value.length) {
    return null
  }
  return records.value.reduce(
    (acc, row) => ({
      fiatSuccessCount: acc.fiatSuccessCount + Number(row.fiatSuccessCount || 0),
      fiatSuccessAmount: acc.fiatSuccessAmount + Number(row.fiatSuccessAmount || 0),
      usdtSuccessCount: acc.usdtSuccessCount + Number(row.usdtSuccessCount || 0),
      usdtSuccessAmount: acc.usdtSuccessAmount + Number(row.usdtSuccessAmount || 0),
    }),
    {
      fiatSuccessCount: 0,
      fiatSuccessAmount: 0,
      usdtSuccessCount: 0,
      usdtSuccessAmount: 0,
    },
  )
})

function buildParams() {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (timeRange.value?.[0]) {
    params.startTime = `${timeRange.value[0]}T00:00:00`
  }
  if (timeRange.value?.[1]) {
    params.endTime = `${timeRange.value[1]}T00:00:00`
  }
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await paymentApi.listRechargeReport(buildParams())
    const data = res.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  query.pageNum = 1
  query.pageSize = 20
  timeRange.value = null
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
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
  min-width: 160px;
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

    &.highlight {
      color: var(--color-primary);
    }
  }
}

.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
