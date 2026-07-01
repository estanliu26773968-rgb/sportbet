<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="用户ID">
        <el-input
          v-model="query.userId"
          placeholder="数字用户ID"
          clearable
          style="width: 140px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="用户名">
        <el-input
          v-model="query.username"
          placeholder="如 qin123456"
          clearable
          style="width: 160px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 位用户</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="userId" label="用户ID" width="120" />
      <el-table-column prop="username" label="用户名" min-width="140">
        <template #default="{ row }">{{ row.username || '—' }}</template>
      </el-table-column>
      <el-table-column prop="availableBalance" label="可用余额" min-width="140">
        <template #default="{ row }">{{ formatMoney(row.availableBalance) }}</template>
      </el-table-column>
      <el-table-column prop="frozenBalance" label="冻结余额" min-width="140">
        <template #default="{ row }">{{ formatMoney(row.frozenBalance) }}</template>
      </el-table-column>
      <el-table-column prop="totalAssets" label="总资产" min-width="140">
        <template #default="{ row }">
          <span class="total-assets">{{ formatMoney(row.totalAssets) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as fundAuditApi from '@/api/fundAudit'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 20,
  userId: '',
  username: '',
})

function buildParams() {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  const rawUserId = String(query.userId ?? '').trim()
  if (rawUserId && /^\d+$/.test(rawUserId)) {
    params.userId = Number(rawUserId)
  } else if (rawUserId && !query.username) {
    // 非数字输入视为用户名，避免 userId=NaN 触发参数校验失败
    params.username = rawUserId
  }
  if (query.username) params.username = query.username.trim()
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await fundAuditApi.listFundOverview(buildParams())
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
  query.username = ''
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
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

.total-assets {
  font-weight: 600;
  color: var(--color-success);
}
</style>
