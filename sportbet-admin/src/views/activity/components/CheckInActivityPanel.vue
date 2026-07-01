<template>
  <div>
    <ActivityTypePanel :activity-type="ACTIVITY_TYPE.DAILY_CHECKIN" :show-records="false" />

    <h4 class="sub-title">签到记录</h4>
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
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="checkInDate" label="签到日期" min-width="120" />
      <el-table-column prop="streakDay" label="连续天数" width="100" />
      <el-table-column prop="rewardAmount" label="奖励金额" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.rewardAmount) }}</template>
      </el-table-column>
      <el-table-column prop="rewardRecordId" label="奖励单ID" min-width="120">
        <template #default="{ row }">{{ row.rewardRecordId ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="签到时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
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
        @current-change="fetchRecords"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as activityApi from '@/api/activity'
import ActivityTypePanel from '@/views/activity/components/ActivityTypePanel.vue'
import { ACTIVITY_TYPE, buildCheckInParams, createCheckInQuery } from '@/constants/activity'
import { formatDateTime, formatMoney } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive(createCheckInQuery())

async function fetchRecords() {
  loading.value = true
  try {
    const res = await activityApi.listCheckInRecords(buildCheckInParams(query))
    const data = res.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchRecords()
}

function handleReset() {
  Object.assign(query, createCheckInQuery())
  fetchRecords()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchRecords()
}

onMounted(fetchRecords)
</script>

<style scoped lang="scss">
.sub-title {
  margin: 8px 0 12px;
  font-size: 14px;
  font-weight: 600;
}
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
