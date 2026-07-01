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
      <el-form-item label="账户类型">
        <el-select
          v-model="query.accountType"
          placeholder="全部"
          clearable
          style="width: 140px"
        >
          <el-option
            v-for="item in ACCOUNT_TYPE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="审计结果">
        <el-select
          v-model="query.consistent"
          placeholder="全部"
          clearable
          style="width: 140px"
        >
          <el-option label="账实一致" :value="true" />
          <el-option label="账实不一致" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 个账户</span>
      <span v-if="inconsistentCount > 0" class="warn-text">
        发现 {{ inconsistentCount }} 个账实不一致账户
      </span>
    </div>

    <el-table v-loading="loading" :data="displayRecords" stripe border>
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="accountId" label="账户ID" width="100" />
      <el-table-column prop="accountType" label="账户类型" width="110">
        <template #default="{ row }">
          {{ getAccountTypeLabel(row.accountType) }}
        </template>
      </el-table-column>
      <el-table-column prop="currency" label="币种" width="80" />
      <el-table-column prop="chainType" label="链类型" width="100">
        <template #default="{ row }">{{ row.chainType || '—' }}</template>
      </el-table-column>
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
      <el-table-column prop="consistent" label="审计结果" width="110">
        <template #default="{ row }">
          <el-tag :type="row.consistent ? 'success' : 'danger'" size="small">
            {{ row.consistent ? '一致' : '不一致' }}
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
import * as walletApi from '@/api/wallet'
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

const inconsistentCount = computed(() =>
  records.value.filter((row) => row.consistent === false).length,
)

const displayRecords = computed(() => {
  if (query.consistent === '' || query.consistent == null) {
    return records.value
  }
  return records.value.filter((row) => row.consistent === query.consistent)
})

function buildParams() {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.userId) {
    params.userId = Number(query.userId)
  }
  if (query.accountType) {
    params.accountType = query.accountType
  }
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await walletApi.listWalletAudit(buildParams())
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
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}

.warn-text {
  margin-left: 16px;
  color: var(--color-danger);
  font-size: 13px;
}
</style>
