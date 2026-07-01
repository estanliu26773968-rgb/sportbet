<template>
  <div>
    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="agentId" label="代理ID" width="100" />
      <el-table-column prop="agentCode" label="代理编码" min-width="120" />
      <el-table-column prop="reportDate" label="报表日期" width="120" />
      <el-table-column prop="betUserCount" label="投注人数" width="100" />
      <el-table-column prop="betAmount" label="团队投注额" min-width="130">
        <template #default="{ row }">{{ formatMoney(row.betAmount) }}</template>
      </el-table-column>
      <el-table-column prop="winLossAmount" label="团队盈亏" min-width="130">
        <template #default="{ row }">{{ formatMoney(row.winLossAmount) }}</template>
      </el-table-column>
      <el-table-column prop="commissionAmount" label="佣金" min-width="120">
        <template #default="{ row }">{{ formatMoney(row.commissionAmount) }}</template>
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
import { createOrderQuery } from '@/constants/orderStatus'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive(createOrderQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await agentApi.listAgentReports({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    })
    const data = res.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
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
