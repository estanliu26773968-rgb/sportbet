<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">推送日志</h2>
      <p class="page-desc">站内信 / WebSocket / Push 推送记录</p>
    </div>

    <div class="page-card">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item label="通道">
          <el-select v-model="query.channel" clearable>
            <el-option label="站内信" value="INBOX" />
            <el-option label="WebSocket" value="WEBSOCKET" />
            <el-option label="APP Push" value="PUSH" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.pushStatus" clearable>
            <el-option label="成功" value="SUCCESS" />
            <el-option label="失败" value="FAILED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="logs" stripe border>
        <el-table-column prop="messageNo" label="消息编号" width="180" />
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="channel" label="通道" width="100" />
        <el-table-column prop="pushStatusLabel" label="状态" width="80" />
        <el-table-column prop="errorMsg" label="错误信息" min-width="160" show-overflow-tooltip />
        <el-table-column prop="pushedAt" label="推送时间" width="170" />
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        style="margin-top:16px; justify-content:flex-end"
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listMessageLogs } from '@/api/message'

const loading = ref(false)
const logs = ref([])
const total = ref(0)
const query = reactive({ userId: '', channel: '', pushStatus: '', page: 1, pageSize: 20 })

async function loadData() {
  loading.value = true
  try {
    const params = { ...query }
    if (params.userId) params.userId = Number(params.userId)
    else delete params.userId
    if (!params.channel) delete params.channel
    if (!params.pushStatus) delete params.pushStatus
    const res = await listMessageLogs(params)
    const data = res.data?.data ?? res.data
    logs.value = data?.list ?? data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>
