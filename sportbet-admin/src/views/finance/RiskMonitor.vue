<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">风险资金监控</h2>
      <p class="page-desc">大额交易、循环充提、频繁提现等异常资金行为</p>
    </div>
    <div class="page-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.riskType" clearable>
            <el-option v-for="o in FINANCE_RISK_TYPES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable>
            <el-option label="待处理" value="PENDING" />
            <el-option label="已确认" value="CONFIRMED" />
            <el-option label="已解除" value="DISMISSED" />
            <el-option label="已冻结" value="FROZEN" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="load">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="userId" label="UID" width="120" />
        <el-table-column prop="riskTypeLabel" label="风险类型" width="110" />
        <el-table-column prop="riskScore" label="评分" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.riskScore >= 80 ? 'danger' : row.riskScore >= 60 ? 'warning' : 'info'">{{ row.riskScore }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="riskReason" label="原因" min-width="180" />
        <el-table-column prop="relatedAmount" label="关联金额" width="100" align="right" />
        <el-table-column prop="statusLabel" label="状态" width="90" />
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column v-if="canRisk" label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button link type="danger" @click="handle(row, true, false)">确认风险</el-button>
              <el-button link type="primary" @click="handle(row, false, false)">解除</el-button>
              <el-button link type="warning" @click="handle(row, true, true)">冻结账户</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="query.page" :total="total" layout="total, prev, pager, next" style="margin-top:16px" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/finance'
import { FINANCE_RISK_TYPES } from '@/constants/finance'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canRisk = computed(() => userStore.canWrite || userStore.role === 'FINANCE')
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, userId: '', riskType: '', status: 'PENDING' })

async function load() {
  loading.value = true
  try {
    const params = { ...query, userId: query.userId || undefined }
    const res = await api.listFinanceRisks(params)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

async function handle(row, approved, freeze) {
  await api.handleFinanceRisk(row.id, { approved, freezeAccount: freeze, remark: approved ? '确认风险' : '解除风险' })
  ElMessage.success('处理成功')
  load()
}

onMounted(load)
</script>
