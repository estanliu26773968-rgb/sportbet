<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">推荐奖励统计</h2>
      <p class="page-desc">按活动维度统计参与、达标、领取与发放数据</p>
    </div>
    <div class="page-card">
      <el-button type="primary" :loading="loading" @click="loadData">刷新</el-button>
      <el-table v-loading="loading" :data="stats" stripe border style="margin-top:16px">
        <el-table-column prop="activityName" label="活动名称" min-width="140" />
        <el-table-column prop="activityCode" label="活动编码" width="160" />
        <el-table-column prop="participantCount" label="参与人数" width="90" align="center" />
        <el-table-column prop="qualifiedCount" label="达标人数" width="90" align="center" />
        <el-table-column prop="claimedCount" label="领取人数" width="90" align="center" />
        <el-table-column prop="pendingReviewCount" label="审核中" width="80" align="center" />
        <el-table-column prop="issuedCount" label="已发放人数" width="100" align="center" />
        <el-table-column prop="issuedAmount" label="已发放金额" width="110" align="right" />
        <el-table-column prop="pendingAmount" label="待发放金额" width="110" align="right" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import * as api from '@/api/promotionReward'

const loading = ref(false)
const stats = ref([])

async function loadData() {
  loading.value = true
  try {
    const res = await api.listRewardStats()
    stats.value = res.data.data ?? []
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>
