<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">账变列表</h2>
      <p class="page-desc">平台所有用户资金变动记录，支持追溯与导出</p>
    </div>
    <div class="page-card">
      <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
        <el-form-item label="开始日期">
          <el-date-picker v-model="query.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="开始" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="query.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="结束" />
        </el-form-item>
        <el-form-item label="用户名">
          <el-input v-model="query.username" clearable style="width: 130px" />
        </el-form-item>
        <el-form-item label="用户ID">
          <el-input v-model="query.userId" clearable style="width: 120px" />
        </el-form-item>
        <el-form-item label="订单号">
          <el-input v-model="query.orderNo" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="账变类型">
          <el-select v-model="query.changeType" clearable style="width: 140px">
            <el-option v-for="o in ACCOUNT_CHANGE_TYPES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.changeStatus" clearable style="width: 110px">
            <el-option v-for="o in ACCOUNT_CHANGE_STATUS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
          <el-button @click="handleExport">导出Excel</el-button>
        </el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="createdAt" label="时间" min-width="160" />
        <el-table-column prop="username" label="用户名" width="110" />
        <el-table-column prop="userId" label="UID" width="100" />
        <el-table-column prop="changeNo" label="账变单号" min-width="150" />
        <el-table-column prop="changeTypeLabel" label="账变类型" width="110" />
        <el-table-column prop="beforeBalance" label="变动前" width="100" align="right" />
        <el-table-column prop="amount" label="变动金额" width="100" align="right" />
        <el-table-column prop="afterBalance" label="变动后" width="100" align="right" />
        <el-table-column prop="currency" label="币种" width="70" />
        <el-table-column prop="sourceModule" label="来源模块" width="100" />
        <el-table-column prop="relatedOrderNo" label="关联订单号" min-width="140" />
        <el-table-column prop="operatorName" label="操作人" width="100" />
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
      </el-table>
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        class="pagination"
        layout="total, prev, pager, next"
        :total="total"
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as operationApi from '@/api/operation'
import { ACCOUNT_CHANGE_TYPES, ACCOUNT_CHANGE_STATUS } from '@/constants/operation'

const query = reactive({ pageNum: 1, pageSize: 20, startTime: '', endTime: '', username: '', userId: '', orderNo: '', changeType: '', changeStatus: '' })
const records = ref([])
const total = ref(0)
const loading = ref(false)

async function loadData() {
  loading.value = true
  try {
    const params = { ...query, userId: query.userId || undefined }
    const res = await operationApi.listAccountChanges(params)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  loadData()
}

async function handleExport() {
  try {
    const res = await operationApi.exportAccountChanges({ ...query, userId: query.userId || undefined })
    const blob = new Blob([res.data], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'account-change.csv'
    a.click()
    URL.revokeObjectURL(url)
  } catch {
    ElMessage.error('导出失败')
  }
}

loadData()
</script>

<style scoped>
.page-desc { margin-top: 4px; color: var(--text-secondary); font-size: 13px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
