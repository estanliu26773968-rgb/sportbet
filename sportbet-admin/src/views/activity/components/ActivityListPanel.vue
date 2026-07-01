<template>
  <div>
    <div class="table-toolbar">
      <el-button type="primary" :loading="loading" @click="fetchList">刷新</el-button>
      <span class="total-text">共 {{ records.length }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="activityId" label="活动ID" width="100" />
      <el-table-column prop="activityCode" label="活动编码" min-width="120" />
      <el-table-column prop="activityName" label="活动名称" min-width="140" />
      <el-table-column prop="activityType" label="活动类型" width="120" />
      <el-table-column prop="status" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="budget" label="预算" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.budget) }}</template>
      </el-table-column>
      <el-table-column prop="usedBudget" label="已用预算" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.usedBudget) }}</template>
      </el-table-column>
      <el-table-column prop="startTime" label="开始时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.startTime) }}</template>
      </el-table-column>
      <el-table-column prop="endTime" label="结束时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.endTime) }}</template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import * as activityApi from '@/api/activity'
import { formatDateTime, formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])

async function fetchList() {
  loading.value = true
  try {
    const res = await activityApi.listActivities()
    records.value = res.data.data ?? []
  } finally {
    loading.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.table-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
