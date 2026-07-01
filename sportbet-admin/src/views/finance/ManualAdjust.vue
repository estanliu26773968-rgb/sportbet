<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">人工加减款</h2>
      <p class="page-desc">运营申请、财务审批，强制写入账变记录</p>
    </div>
    <div v-if="canApply" class="page-card" style="margin-bottom:16px">
      <h3>申请调账</h3>
      <el-form :model="form" :inline="true" style="margin-top:12px">
        <el-form-item label="用户ID"><el-input v-model="form.userId" /></el-form-item>
        <el-form-item label="方向">
          <el-select v-model="form.direction"><el-option label="加款" value="IN" /><el-option label="扣款" value="OUT" /></el-select>
        </el-form-item>
        <el-form-item label="金额"><el-input-number v-model="form.amount" :min="0.01" :precision="2" /></el-form-item>
        <el-form-item label="原因"><el-input v-model="form.reason" style="width:200px" /></el-form-item>
        <el-form-item><el-button type="primary" @click="submitApply">提交申请</el-button></el-form-item>
      </el-form>
    </div>
    <div class="page-card">
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="adjustNo" label="单号" width="150" />
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="directionLabel" label="方向" width="80" />
        <el-table-column prop="amount" label="金额" width="100" align="right" />
        <el-table-column prop="beforeBalance" label="变动前" width="100" align="right" />
        <el-table-column prop="afterBalance" label="变动后" width="100" align="right" />
        <el-table-column prop="reason" label="原因" min-width="140" />
        <el-table-column prop="operatorName" label="操作人" width="90" />
        <el-table-column prop="approverName" label="审批人" width="90" />
        <el-table-column prop="statusLabel" label="状态" width="90" />
        <el-table-column v-if="canApprove" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button link type="primary" @click="handleApprove(row, true)">批准</el-button>
              <el-button link type="danger" @click="handleApprove(row, false)">拒绝</el-button>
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
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canApply = computed(() => userStore.canWrite)
const canApprove = computed(() => userStore.role === 'FINANCE' || userStore.role === 'ADMIN')
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20 })
const form = reactive({ userId: '', direction: 'IN', amount: 100, reason: '' })

async function load() {
  loading.value = true
  try {
    const res = await api.listFinanceAdjusts(query)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

async function submitApply() {
  await api.applyFinanceAdjust({ ...form, userId: Number(form.userId) })
  ElMessage.success('申请已提交')
  load()
}

async function handleApprove(row, approved) {
  await api.approveFinanceAdjust(row.id, approved, approved ? '财务批准' : '财务拒绝')
  ElMessage.success(approved ? '已执行' : '已拒绝')
  load()
}

onMounted(load)
</script>
