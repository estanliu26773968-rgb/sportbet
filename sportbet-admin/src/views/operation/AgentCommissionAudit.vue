<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">佣金审核</h2>
      <p class="page-desc">周期佣金结算审核，支持批量发放</p>
    </div>
    <div class="page-card">
      <div class="toolbar">
        <el-button v-if="canIssue" type="success" :disabled="!selectedIds.length" @click="handleBatchIssue">批量发放</el-button>
      </div>
      <el-form :model="query" inline class="search-form">
        <el-form-item label="用户名"><el-input v-model="query.username" clearable style="width:120px" /></el-form-item>
        <el-form-item label="周期"><el-input v-model="query.settlePeriod" clearable style="width:120px" placeholder="2026-06-08" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.auditStatus" clearable style="width:120px">
            <el-option v-for="o in COMMISSION_AUDIT_STATUS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border @selection-change="onSelect">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="username" label="用户名" width="110" />
        <el-table-column prop="levelCode" label="等级" width="90" />
        <el-table-column prop="settlePeriod" label="结算周期" width="110" />
        <el-table-column prop="validBetAmount" label="有效投注" width="100" align="right" />
        <el-table-column prop="netLossAmount" label="净亏损" width="100" align="right" />
        <el-table-column prop="commissionAmount" label="佣金金额" width="100" align="right" />
        <el-table-column prop="auditStatusLabel" label="状态" width="90" />
        <el-table-column prop="auditorName" label="审核人" width="100" />
        <el-table-column prop="issueTime" label="发放时间" min-width="160" />
        <el-table-column v-if="canWrite" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.auditStatus === 'PENDING_AUDIT'" link type="primary" @click="approve(row)">通过</el-button>
            <el-button v-if="row.auditStatus === 'PENDING_AUDIT'" link type="danger" @click="reject(row)">拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" class="pagination" layout="total, prev, pager, next" :total="total" @current-change="loadData" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/agentCommission'
import { COMMISSION_AUDIT_STATUS } from '@/constants/agentCommission'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const canIssue = computed(() => ['ADMIN', 'OPERATOR', 'FINANCE'].includes(userStore.role?.toUpperCase()))

const query = reactive({ pageNum: 1, pageSize: 20, username: '', settlePeriod: '', auditStatus: '' })
const records = ref([])
const total = ref(0)
const loading = ref(false)
const selectedIds = ref([])

function onSelect(rows) { selectedIds.value = rows.map((r) => r.id) }

async function loadData() {
  loading.value = true
  try {
    const res = await api.listCommissionAudits(query)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

function handleSearch() { query.pageNum = 1; loadData() }

async function approve(row) {
  await api.approveCommissionAudit({ id: row.id })
  ElMessage.success('审核通过')
  loadData()
}

async function reject(row) {
  const { value } = await ElMessageBox.prompt('驳回原因', '拒绝', { confirmButtonText: '确定', cancelButtonText: '取消' })
  await api.rejectCommissionAudit({ id: row.id, remark: value || '审核驳回' })
  ElMessage.success('已驳回')
  loadData()
}

async function handleBatchIssue() {
  const res = await api.batchIssueCommission({ ids: selectedIds.value })
  ElMessage.success(`已发放 ${res.data.data?.issued ?? 0} 笔`)
  selectedIds.value = []
  loadData()
}

onMounted(loadData)
</script>
