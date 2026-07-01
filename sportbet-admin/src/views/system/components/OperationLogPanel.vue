<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="操作人">
        <el-input v-model="query.operatorName" placeholder="操作人" clearable style="width: 140px" />
      </el-form-item>
      <el-form-item label="模块">
        <el-select v-model="query.module" placeholder="全部" clearable style="width: 140px">
          <el-option v-for="item in OPERATION_MODULE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="操作">
        <el-input v-model="query.action" placeholder="操作编码" clearable style="width: 140px" />
      </el-form-item>
      <el-form-item label="IP">
        <el-input v-model="query.ip" placeholder="IP" clearable style="width: 140px" />
      </el-form-item>
      <el-form-item label="时间范围">
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始"
          end-placeholder="结束"
          value-format="YYYY-MM-DDTHH:mm:ss"
          style="width: 360px"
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
      <el-table-column prop="createdAt" label="操作时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="operatorName" label="操作人" min-width="110" />
      <el-table-column prop="moduleDesc" label="模块" width="90" />
      <el-table-column prop="actionDesc" label="操作" min-width="110" />
      <el-table-column prop="targetType" label="目标类型" width="100">
        <template #default="{ row }">{{ row.targetType || '—' }}</template>
      </el-table-column>
      <el-table-column prop="targetId" label="目标ID" min-width="140" show-overflow-tooltip />
      <el-table-column prop="ip" label="IP" min-width="130">
        <template #default="{ row }">{{ row.ip || '—' }}</template>
      </el-table-column>
      <el-table-column prop="durationMs" label="耗时(ms)" width="90">
        <template #default="{ row }">{{ row.durationMs ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="requestParams" label="请求参数" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ row.requestParams || '—' }}</template>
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
import * as auditApi from '@/api/audit'
import { OPERATION_MODULE_OPTIONS, buildAuditLogParams, createAuditLogQuery } from '@/constants/auditLog'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)
const query = reactive(createAuditLogQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await auditApi.listOperationLogs(buildAuditLogParams(query, timeRange.value))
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
  Object.assign(query, createAuditLogQuery())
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
.table-toolbar {
  margin-bottom: 12px;
}
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
