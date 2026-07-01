<template>
  <div>
    <div class="page-header"><h2 class="page-title">用户行为日志</h2></div>
    <div class="page-card">
      <el-form :model="query" inline @submit.prevent="handleSearch">
        <el-form-item label="开始日期">
          <el-date-picker v-model="query.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="query.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="用户名"><el-input v-model="query.username" clearable style="width:120px" /></el-form-item>
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable style="width:120px" /></el-form-item>
        <el-form-item label="行为类型">
          <el-select v-model="query.actionType" clearable style="width:130px">
            <el-option v-for="o in USER_ACTION_TYPES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="createdAt" label="时间" min-width="160" />
        <el-table-column prop="username" label="用户名" width="110" />
        <el-table-column prop="userId" label="UID" width="100" />
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column prop="device" label="设备" min-width="140" show-overflow-tooltip />
        <el-table-column prop="actionTypeLabel" label="行为类型" width="110" />
        <el-table-column prop="actionDetail" label="详细内容" min-width="200" show-overflow-tooltip />
      </el-table>
      <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" class="pagination" layout="total, prev, pager, next" :total="total" @current-change="loadData" />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import * as operationApi from '@/api/operation'
import { USER_ACTION_TYPES } from '@/constants/operation'

const query = reactive({ pageNum: 1, pageSize: 20, startTime: '', endTime: '', username: '', userId: '', actionType: '' })
const records = ref([])
const total = ref(0)
const loading = ref(false)

async function loadData() {
  loading.value = true
  try {
    const res = await operationApi.listUserActions({ ...query, userId: query.userId || undefined })
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}
function handleSearch() { query.pageNum = 1; loadData() }
loadData()
</script>

<style scoped>.pagination { margin-top: 16px; justify-content: flex-end; }</style>
