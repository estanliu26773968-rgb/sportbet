<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">消息中心</h2>
      <p class="page-desc">全平台统一消息与通知管理概览</p>
    </div>

    <el-row :gutter="16" class="stats-row">
      <el-col :span="4" v-for="s in statCards" :key="s.key">
        <div class="stat-card">
          <div class="stat-label">{{ s.label }}</div>
          <div class="stat-value">{{ s.value }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <div class="page-card">
          <h3>消息类型分布</h3>
          <el-table :data="typeRows" stripe border size="small">
            <el-table-column prop="label" label="类型" />
            <el-table-column prop="count" label="数量" align="right" />
          </el-table>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="page-card">
          <h3>推送通道分布</h3>
          <el-table :data="channelRows" stripe border size="small">
            <el-table-column prop="label" label="通道" />
            <el-table-column prop="count" label="次数" align="right" />
          </el-table>
        </div>
      </el-col>
    </el-row>

    <div class="page-card" style="margin-top:16px">
      <div class="toolbar">
        <h3>快捷入口</h3>
      </div>
      <el-space wrap>
        <el-button type="primary" @click="$router.push('/operation/message-template')">模板管理</el-button>
        <el-button type="success" @click="$router.push('/operation/message-send')">发送消息</el-button>
        <el-button @click="$router.push('/operation/message-log')">推送日志</el-button>
      </el-space>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getMessageStats } from '@/api/message'

const stats = ref(null)

const statCards = computed(() => {
  const s = stats.value || {}
  return [
    { key: 'total', label: '消息总数', value: s.totalMessages ?? 0 },
    { key: 'today', label: '今日发送', value: s.todayMessages ?? 0 },
    { key: 'pending', label: '待广播', value: s.pendingBroadcasts ?? 0 },
    { key: 'failed', label: '推送失败', value: s.failedPushes ?? 0 },
    { key: 'tpl', label: '模板数', value: s.templateCount ?? 0 },
  ]
})

const typeRows = computed(() => {
  const dist = stats.value?.typeDistribution || {}
  return Object.entries(dist).map(([label, count]) => ({ label, count }))
})

const channelRows = computed(() => {
  const dist = stats.value?.channelDistribution || {}
  return Object.entries(dist).map(([label, count]) => ({ label, count }))
})

async function loadData() {
  const res = await getMessageStats()
  stats.value = res.data?.data ?? res.data
}

onMounted(loadData)
</script>

<style scoped>
.stats-row .stat-card {
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  padding: 16px;
  text-align: center;
}
.stat-label { color: var(--el-text-color-secondary); font-size: 13px; }
.stat-value { font-size: 24px; font-weight: 600; margin-top: 8px; }
</style>
