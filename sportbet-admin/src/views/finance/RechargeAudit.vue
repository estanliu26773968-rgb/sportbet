<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">充值审核</h2>
      <p class="page-desc">审核所有用户充值记录（法币/USDT/第三方）</p>
    </div>
    <div class="page-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.auditStatus" clearable>
            <el-option v-for="o in FINANCE_RECHARGE_STATUSES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="支付方式">
          <el-select v-model="query.payMethod" clearable>
            <el-option label="银行卡" value="BANK" />
            <el-option label="USDT" value="USDT" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="load">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="username" label="用户名" width="100" />
        <el-table-column prop="userId" label="UID" width="120" />
        <el-table-column prop="amount" label="充值金额" width="100" align="right" />
        <el-table-column prop="payMethod" label="支付方式" width="90" />
        <el-table-column prop="orderNo" label="订单号" width="160" />
        <el-table-column prop="arrivalStatus" label="到账" width="80" />
        <el-table-column prop="auditStatusLabel" label="状态" width="90" />
        <el-table-column prop="submitTime" label="提交时间" width="160" />
        <el-table-column prop="auditorName" label="审核人" width="90" />
        <el-table-column v-if="canAudit" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.auditStatus === 'PENDING'">
              <el-button link type="primary" @click="handleAudit(row, 'APPROVE')">通过</el-button>
              <el-button link type="danger" @click="handleAudit(row, 'REJECT')">驳回</el-button>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/finance'
import { FINANCE_RECHARGE_STATUSES } from '@/constants/finance'
import { canFinanceAudit } from '@/utils/permission'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canAudit = computed(() => canFinanceAudit(userStore.role) || userStore.canWrite)
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, userId: '', auditStatus: '', payMethod: '' })

async function load() {
  loading.value = true
  try {
    const params = { ...query, userId: query.userId || undefined }
    const res = await api.listFinanceRechargeAudits(params)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

async function handleAudit(row, action) {
  const { value } = await ElMessageBox.prompt('审核备注', action === 'APPROVE' ? '通过' : '驳回')
  await api.auditFinanceRecharge(row.id, { action, remark: value })
  ElMessage.success('操作成功')
  load()
}

onMounted(load)
</script>
