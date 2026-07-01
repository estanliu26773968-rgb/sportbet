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
      <el-form-item label="状态">
        <el-select
          v-model="query.status"
          placeholder="全部"
          clearable
          style="width: 140px"
        >
          <el-option
            v-for="item in UNFREEZE_STATUS_OPTIONS"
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
      <span class="total-text">共 {{ total }} 条解冻/扣款记录</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="freezeNo" label="冻结单号" min-width="170" show-overflow-tooltip />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="accountId" label="账户ID" width="100" />
      <el-table-column prop="bizType" label="业务类型" min-width="130">
        <template #default="{ row }">
          {{ getLedgerBizTypeLabel(row.bizType) }}
        </template>
      </el-table-column>
      <el-table-column prop="bizOrderNo" label="业务单号" min-width="160" show-overflow-tooltip />
      <el-table-column prop="amount" label="金额" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.amount, resolveLedgerCurrency(row.bizType)) }}
        </template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getUnfreezeStatusTagType(row.status)" size="small">
            {{ row.statusDesc || '—' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="ledgerId" label="冻结流水ID" width="120" />
      <el-table-column prop="unfreezeLedgerId" label="解冻流水ID" width="120">
        <template #default="{ row }">{{ row.unfreezeLedgerId || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="冻结时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="解冻/扣款时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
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
  resolveLedgerCurrency,
} from '@/constants/ledgerBizType'
import { formatDateTime, formatMoney } from '@/utils/format'

const UNFREEZE_STATUS_OPTIONS = [
  { value: 1, label: '已解冻' },
  { value: 2, label: '已扣款' },
]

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
  status: '',
})

function getUnfreezeStatusTagType(status) {
  if (status === 1) {
    return 'success'
  }
  if (status === 2) {
    return 'info'
  }
  return 'warning'
}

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
  if (query.status !== '' && query.status != null) {
    params.status = query.status
  }
  if (timeRange.value?.[0]) {
    params.startTime = timeRange.value[0]
  }
  if (timeRange.value?.[1]) {
    params.endTime = timeRange.value[1]
  }
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await walletApi.listUnfreezeRecords(buildParams())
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
  query.status = ''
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
</style>
