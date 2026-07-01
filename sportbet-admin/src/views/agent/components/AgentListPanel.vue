<template>
  <div>
    <OrderQueryBar
      v-model:time-range="timeRange"
      :query="query"
      :loading="loading"
      :show-order-no="false"
      :show-status="false"
      @search="handleSearch"
      @reset="handleReset"
    />

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="agentId" label="代理ID" width="100" />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="agentCode" label="代理编码" min-width="120" />
      <el-table-column prop="agentLevel" label="层级" width="100" />
      <el-table-column prop="parentAgentId" label="上级代理" width="100">
        <template #default="{ row }">{{ row.parentAgentId ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="teamCount" label="团队人数" width="100" />
      <el-table-column prop="totalBetAmount" label="团队投注额" min-width="130">
        <template #default="{ row }">{{ formatMoney(row.totalBetAmount) }}</template>
      </el-table-column>
      <el-table-column prop="totalCommission" label="累计佣金" min-width="130">
        <template #default="{ row }">{{ formatMoney(row.totalCommission) }}</template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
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
import * as agentApi from '@/api/agent'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import { buildOrderQueryParams, createOrderQuery } from '@/constants/orderStatus'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)
const query = reactive(createOrderQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await agentApi.listAgents(buildOrderQueryParams(query, timeRange.value))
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
  Object.assign(query, createOrderQuery())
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
