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
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="userId" label="用户ID" width="110" />
      <el-table-column prop="accountType" label="账户类型" width="110">
        <template #default="{ row }">
          {{ getAccountTypeLabel(row.accountType) }}
        </template>
      </el-table-column>
      <el-table-column prop="currency" label="币种" width="90" />
      <el-table-column prop="chainType" label="链类型" width="100">
        <template #default="{ row }">{{ row.chainType || '—' }}</template>
      </el-table-column>
      <el-table-column prop="availableBalance" label="可用余额" min-width="130">
        <template #default="{ row }">
          {{ formatMoney(row.availableBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
        </template>
      </el-table-column>
      <el-table-column prop="frozenBalance" label="冻结余额" min-width="130">
        <template #default="{ row }">
          {{ formatMoney(row.frozenBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
            {{ row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.userId)">钱包详情</el-button>
          <el-button link type="primary" @click="goMember(row.userId)">会员详情</el-button>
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

    <el-drawer
      v-model="drawerVisible"
      title="钱包详情"
      size="520px"
      destroy-on-close
    >
      <div v-loading="detailLoading">
        <template v-if="walletDetail">
          <el-descriptions :column="2" border class="summary-desc">
            <el-descriptions-item label="用户ID">{{ walletDetail.userId }}</el-descriptions-item>
            <el-descriptions-item label="法币余额">
              {{ formatMoney(walletDetail.fiatBalance) }}
            </el-descriptions-item>
            <el-descriptions-item label="法币冻结">
              {{ formatMoney(walletDetail.fiatFrozen) }}
            </el-descriptions-item>
            <el-descriptions-item label="USDT余额">
              {{ formatMoney(walletDetail.usdtBalance, 'USDT') }}
            </el-descriptions-item>
            <el-descriptions-item label="USDT冻结">
              {{ formatMoney(walletDetail.usdtFrozen, 'USDT') }}
            </el-descriptions-item>
          </el-descriptions>

          <h4 class="sub-title">账户明细</h4>
          <el-table :data="walletDetail.accounts || []" stripe border size="small">
            <el-table-column prop="accountType" label="类型" width="90">
              <template #default="{ row }">
                {{ getAccountTypeLabel(row.accountType) }}
              </template>
            </el-table-column>
            <el-table-column prop="currency" label="币种" width="80" />
            <el-table-column prop="availableBalance" label="可用" min-width="110">
              <template #default="{ row }">
                {{ formatMoney(row.availableBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
              </template>
            </el-table-column>
            <el-table-column prop="frozenBalance" label="冻结" min-width="110">
              <template #default="{ row }">
                {{ formatMoney(row.frozenBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
              </template>
            </el-table-column>
          </el-table>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as walletApi from '@/api/wallet'
import { ACCOUNT_TYPE_OPTIONS, getAccountTypeLabel } from '@/constants/ledgerBizType'
import { formatMoney } from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const records = ref([])
const total = ref(0)

const drawerVisible = ref(false)
const detailLoading = ref(false)
const walletDetail = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 20,
  userId: '',
  accountType: '',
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
    const res = await walletApi.listWallets(buildParams())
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
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

async function openDetail(userId) {
  drawerVisible.value = true
  detailLoading.value = true
  walletDetail.value = null
  try {
    const res = await walletApi.getWalletDetail(userId)
    walletDetail.value = res.data.data
  } finally {
    detailLoading.value = false
  }
}

function goMember(userId) {
  router.push(`/member/${userId}`)
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}

.summary-desc {
  margin-bottom: 16px;
}

.sub-title {
  margin: 0 0 12px;
  font-size: 14px;
  color: var(--text-secondary);
}
</style>
