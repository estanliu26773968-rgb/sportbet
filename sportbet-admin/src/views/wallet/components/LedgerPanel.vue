<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="用户ID">
        <el-input
          v-model="query.userId"
          placeholder="用户ID"
          clearable
          style="width: 140px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="业务类型">
        <el-select
          v-model="query.bizType"
          placeholder="全部"
          clearable
          style="width: 160px"
        >
          <el-option
            v-for="item in LEDGER_BIZ_TYPE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="业务单号">
        <el-input
          v-model="query.bizOrderNo"
          placeholder="业务单号"
          clearable
          style="width: 180px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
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

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="ledgerNo" label="流水号" min-width="170" show-overflow-tooltip />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="bizType" label="业务类型" min-width="130">
        <template #default="{ row }">
          {{ getLedgerBizTypeLabel(row.bizType) }}
        </template>
      </el-table-column>
      <el-table-column prop="direction" label="方向" width="80">
        <template #default="{ row }">
          <span :class="getLedgerDirectionClass(row.direction)">
            {{ getLedgerDirectionLabel(row.direction) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="amount" label="金额" min-width="120">
        <template #default="{ row }">
          <span :class="getLedgerDirectionClass(row.direction)">
            {{ formatSignedAmount(row) }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="beforeAvailable" label="变动前可用" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.beforeAvailable, resolveLedgerCurrency(row.bizType)) }}
        </template>
      </el-table-column>
      <el-table-column prop="afterAvailable" label="变动后可用" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.afterAvailable, resolveLedgerCurrency(row.bizType)) }}
        </template>
      </el-table-column>
      <el-table-column prop="beforeFrozen" label="变动前冻结" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.beforeFrozen, resolveLedgerCurrency(row.bizType)) }}
        </template>
      </el-table-column>
      <el-table-column prop="afterFrozen" label="变动后冻结" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.afterFrozen, resolveLedgerCurrency(row.bizType)) }}
        </template>
      </el-table-column>
      <el-table-column prop="bizOrderNo" label="业务单号" min-width="160" show-overflow-tooltip />
      <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">{{ row.remark || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="时间" min-width="170">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="fetchList"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as walletApi from '@/api/wallet'
import {
  LEDGER_BIZ_TYPE_OPTIONS,
  getLedgerBizTypeLabel,
  getLedgerDirectionClass,
  getLedgerDirectionLabel,
  resolveLedgerCurrency,
} from '@/constants/ledgerBizType'
import { formatDateTime, formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 20,
  userId: '',
  bizType: '',
  bizOrderNo: '',
})

function buildParams() {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.userId) {
    params.userId = Number(query.userId)
  }
  if (query.bizType) {
    params.bizType = query.bizType
  }
  if (query.bizOrderNo) {
    params.bizOrderNo = query.bizOrderNo.trim()
  }
  if (timeRange.value?.[0]) {
    params.startTime = timeRange.value[0]
  }
  if (timeRange.value?.[1]) {
    params.endTime = timeRange.value[1]
  }
  return params
}

function formatSignedAmount(row) {
  const currency = resolveLedgerCurrency(row.bizType)
  const formatted = formatMoney(row.amount, currency)
  if (row.direction === 'IN' || row.direction === 'CREDIT' || row.direction === 'UNFREEZE') {
    return `+${formatted}`
  }
  if (row.direction === 'OUT' || row.direction === 'DEBIT' || row.direction === 'FREEZE') {
    if (formatted.startsWith('¥')) {
      return formatted.replace('¥', '-¥')
    }
    return `-${formatted}`
  }
  return formatted
}

async function fetchList() {
  loading.value = true
  try {
    const res = await walletApi.listLedgers(buildParams())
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
  query.userId = ''
  query.bizType = ''
  query.bizOrderNo = ''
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
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}

.amount--in {
  color: var(--color-success);
  font-weight: 600;
}

.amount--out {
  color: var(--color-danger);
  font-weight: 600;
}
</style>
