<template>
  <div>
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="对账逻辑：比较 wallet_account 当前余额与 wallet_ledger 最新一条流水的 after 余额是否一致。"
      class="info-alert"
    />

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
      <el-form-item label="账户类型">
        <el-select v-model="query.accountType" placeholder="全部" clearable style="width: 140px">
          <el-option
            v-for="item in ACCOUNT_TYPE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="对账结果">
        <el-select v-model="query.consistent" placeholder="全部" clearable style="width: 140px">
          <el-option label="正常" :value="true" />
          <el-option label="异常" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 个账户</span>
      <span v-if="abnormalCount > 0" class="warn-text">发现 {{ abnormalCount }} 个异常账户</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="accountId" label="账户ID" width="100" />
      <el-table-column prop="accountType" label="账户类型" width="110">
        <template #default="{ row }">{{ getAccountTypeLabel(row.accountType) }}</template>
      </el-table-column>
      <el-table-column prop="currency" label="币种" width="80" />
      <el-table-column prop="availableBalance" label="账户可用" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.availableBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
        </template>
      </el-table-column>
      <el-table-column prop="frozenBalance" label="账户冻结" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.frozenBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
        </template>
      </el-table-column>
      <el-table-column prop="ledgerAvailableBalance" label="流水可用" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.ledgerAvailableBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
        </template>
      </el-table-column>
      <el-table-column prop="ledgerFrozenBalance" label="流水冻结" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.ledgerFrozenBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
        </template>
      </el-table-column>
      <el-table-column prop="diffAmount" label="差异金额" min-width="120">
        <template #default="{ row }">
          <span :class="row.consistent ? '' : 'diff-warn'">
            {{ formatMoney(row.diffAmount, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
          </span>
        </template>
      </el-table-column>
      <el-table-column prop="consistent" label="对账结果" width="100">
        <template #default="{ row }">
          <el-tag :type="row.consistent ? 'success' : 'danger'" size="small">
            {{ row.consistent ? '正常' : '异常' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="说明" min-width="160" show-overflow-tooltip />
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
import { computed, onMounted, reactive, ref } from 'vue'
import * as fundAuditApi from '@/api/fundAudit'
import { ACCOUNT_TYPE_OPTIONS, getAccountTypeLabel } from '@/constants/ledgerBizType'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 20,
  userId: '',
  accountType: '',
  consistent: '',
})

const abnormalCount = computed(() => records.value.filter((row) => row.consistent === false).length)

function buildParams() {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.userId) params.userId = Number(query.userId)
  if (query.accountType) params.accountType = query.accountType
  if (query.consistent !== '' && query.consistent != null) {
    params.consistent = query.consistent
  }
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await fundAuditApi.listFundReconcile(buildParams())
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
  query.accountType = ''
  query.consistent = ''
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.info-alert {
  margin-bottom: 16px;
}

.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}

.warn-text {
  margin-left: 16px;
  color: var(--color-danger);
  font-size: 13px;
}

.diff-warn {
  color: var(--color-danger);
  font-weight: 600;
}
</style>
