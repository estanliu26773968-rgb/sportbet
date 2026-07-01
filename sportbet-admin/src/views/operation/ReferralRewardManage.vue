<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">推荐鼓励金</h2>
      <p class="page-desc">直属3人且每人月流水≥300，奖励50元/月</p>
    </div>
    <div class="page-card">
      <div class="toolbar">
        <el-date-picker v-model="statMonth" type="month" value-format="YYYY-MM" placeholder="统计月份" />
        <el-button v-if="canWrite" type="primary" @click="handleGenerate">生成名单</el-button>
        <el-button v-if="canIssue" type="success" :disabled="!selectedIds.length" @click="handleBatchIssue">批量发放</el-button>
        <el-button @click="handleExport">导出名单</el-button>
      </div>
      <el-form :model="query" inline class="search-form">
        <el-form-item label="月份"><el-input v-model="query.statMonth" clearable style="width:110px" placeholder="2026-06" /></el-form-item>
        <el-form-item label="用户名"><el-input v-model="query.username" clearable style="width:120px" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable style="width:120px">
            <el-option v-for="o in REFERRAL_REWARD_STATUS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border @selection-change="onSelect">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="username" label="用户名" width="110" />
        <el-table-column prop="userId" label="UID" width="100" />
        <el-table-column prop="qualifiedDirectCount" label="直属达标人数" width="120" />
        <el-table-column prop="teamTurnover" label="团队流水" width="110" align="right" />
        <el-table-column prop="rewardAmount" label="奖励金额" width="100" align="right" />
        <el-table-column prop="statMonth" label="统计月份" width="100" />
        <el-table-column prop="statusLabel" label="状态" width="100" />
        <el-table-column prop="auditorName" label="审核人" width="100" />
        <el-table-column prop="auditedAt" label="审核时间" min-width="160" />
        <el-table-column prop="issuedAt" label="发放时间" min-width="160" />
        <el-table-column v-if="canWrite" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING_AUDIT'" link type="primary" @click="approve(row)">通过</el-button>
            <el-button v-if="row.status === 'PENDING_AUDIT'" link type="danger" @click="reject(row)">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" class="pagination" layout="total, prev, pager, next" :total="total" @current-change="loadData" />
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as operationApi from '@/api/operation'
import { REFERRAL_REWARD_STATUS } from '@/constants/operation'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const canIssue = computed(() => ['ADMIN', 'OPERATOR', 'FINANCE'].includes(userStore.role?.toUpperCase()))

const statMonth = ref('')
const query = reactive({ pageNum: 1, pageSize: 20, statMonth: '', username: '', userId: '', status: '' })
const records = ref([])
const total = ref(0)
const loading = ref(false)
const selectedIds = ref([])

function onSelect(rows) { selectedIds.value = rows.map((r) => r.id) }

async function loadData() {
  loading.value = true
  try {
    const res = await operationApi.listReferralRewards(query)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}
function handleSearch() { query.pageNum = 1; loadData() }

async function handleGenerate() {
  if (!statMonth.value) { ElMessage.warning('请选择统计月份'); return }
  const res = await operationApi.generateReferralList({ statMonth: statMonth.value })
  ElMessage.success(`已生成 ${res.data.data?.created ?? 0} 条`)
  loadData()
}

async function approve(row) {
  await operationApi.approveReferral({ id: row.id })
  ElMessage.success('审核通过')
  loadData()
}

async function reject(row) {
  const { value } = await ElMessageBox.prompt('驳回原因', '审核驳回', { inputValue: '不符合条件' })
  await operationApi.rejectReferral({ id: row.id, remark: value })
  ElMessage.success('已驳回')
  loadData()
}

async function handleBatchIssue() {
  const res = await operationApi.batchIssueReferral({ ids: selectedIds.value })
  ElMessage.success(`已发放 ${res.data.data?.issued ?? 0} 笔`)
  loadData()
}

async function handleExport() {
  const res = await operationApi.exportReferralRewards(query)
  const a = document.createElement('a')
  a.href = URL.createObjectURL(new Blob([res.data], { type: 'text/csv' }))
  a.download = 'referral-reward.csv'
  a.click()
}

loadData()
</script>

<style scoped>
.page-desc { margin-top: 4px; color: var(--text-secondary); font-size: 13px; }
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; align-items: center; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
