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
      <el-form-item label="审核结果">
        <el-select v-model="query.auditResult" placeholder="全部" clearable style="width: 140px">
          <el-option v-for="item in AUDIT_RESULT_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="业务单号">
        <el-input v-model="query.bizOrderNo" placeholder="业务单号" clearable style="width: 180px" />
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
      <el-table-column prop="auditAt" label="审核时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.auditAt) }}</template>
      </el-table-column>
      <el-table-column prop="auditTypeDesc" label="审核类型" width="100" />
      <el-table-column prop="bizOrderNo" label="业务单号" min-width="160" show-overflow-tooltip />
      <el-table-column prop="targetUserId" label="目标用户" width="100">
        <template #default="{ row }">{{ row.targetUserId ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="operatorName" label="操作人" min-width="110" />
      <el-table-column prop="auditResultDesc" label="审核结果" width="110">
        <template #default="{ row }">
          <el-tag :type="getAuditTagType(row.auditResult)" size="small">
            {{ row.auditResultDesc }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ formatRemark(row.remark) }}</template>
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
import {
  AUDIT_RESULT_OPTIONS,
  OPERATION_MODULE_OPTIONS,
  buildAuditLogParams,
  createAuditLogQuery,
} from '@/constants/auditLog'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)
const query = reactive(createAuditLogQuery())

function getAuditTagType(result) {
  if (result === 'AUDIT_APPROVE') return 'success'
  if (result === 'AUDIT_REJECT') return 'danger'
  return 'info'
}

function formatRemark(raw) {
  if (!raw) return '—'
  try {
    const parsed = JSON.parse(raw)
    if (parsed.remark) return parsed.remark
    return raw
  } catch {
    return raw
  }
}

async function fetchList() {
  loading.value = true
  try {
    const res = await auditApi.listAuditRecords(buildAuditLogParams(query, timeRange.value))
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
