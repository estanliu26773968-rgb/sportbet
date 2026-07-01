<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">提现审核</h2>
      <p class="page-desc">审核用户提现申请，支持风控拦截与打款确认</p>
    </div>
    <div class="page-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.auditStatus" clearable>
            <el-option v-for="o in FINANCE_WITHDRAW_STATUSES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="load">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="username" label="用户名" width="100" />
        <el-table-column prop="userId" label="UID" width="120" />
        <el-table-column prop="amount" label="提现金额" width="100" align="right" />
        <el-table-column prop="fee" label="手续费" width="80" align="right" />
        <el-table-column prop="actualAmount" label="到账" width="90" align="right" />
        <el-table-column prop="withdrawMethod" label="方式" width="80" />
        <el-table-column prop="accountInfo" label="收款信息" min-width="140" show-overflow-tooltip />
        <el-table-column prop="riskStatus" label="风控" width="80" />
        <el-table-column prop="auditStatusLabel" label="状态" width="90" />
        <el-table-column prop="applyTime" label="申请时间" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="canAudit && ['PENDING','RISK_REVIEW'].includes(row.auditStatus)">
              <el-button link type="primary" @click="handleAudit(row, 'APPROVE')">通过</el-button>
              <el-button link type="danger" @click="handleAudit(row, 'REJECT')">拒绝</el-button>
            </template>
            <el-button v-if="canPayout && row.auditStatus === 'APPROVED'" link type="success" @click="handleAudit(row, 'MARK_PAID')">确认打款</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="query.page" :total="total" layout="total, prev, pager, next" style="margin-top:16px" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/finance'
import { FINANCE_WITHDRAW_STATUSES } from '@/constants/finance'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canAudit = computed(() => userStore.canWrite || userStore.role === 'FINANCE')
const canPayout = computed(() => userStore.role === 'FINANCE' || userStore.role === 'ADMIN')
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, userId: '', auditStatus: '' })

async function load() {
  loading.value = true
  try {
    const params = { ...query, userId: query.userId || undefined }
    const res = await api.listFinanceWithdrawAudits(params)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

async function handleAudit(row, action) {
  const labels = { APPROVE: '通过', REJECT: '拒绝', MARK_PAID: '确认打款' }
  const { value } = await ElMessageBox.prompt('备注', labels[action])
  await api.auditFinanceWithdraw(row.id, { action, remark: value })
  ElMessage.success('操作成功')
  load()
}

onMounted(load)
</script>
