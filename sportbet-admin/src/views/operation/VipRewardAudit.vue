<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">VIP礼金审核</h2>
      <p class="page-desc">审核用户领取的VIP礼金并发放至钱包</p>
    </div>

    <div class="page-card">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item label="礼金类型">
          <el-select v-model="query.rewardType" clearable>
            <el-option v-for="o in VIP_REWARD_TYPES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable>
            <el-option v-for="o in VIP_REWARD_STATUSES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="recordNo" label="单号" width="160" />
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="levelCode" label="等级" width="80" />
        <el-table-column prop="rewardTypeLabel" label="类型" width="100" />
        <el-table-column prop="rewardAmount" label="金额" width="100" align="right" />
        <el-table-column prop="rewardPeriod" label="周期" width="120" />
        <el-table-column prop="statusLabel" label="状态" width="90" />
        <el-table-column prop="claimTime" label="领取时间" width="160" />
        <el-table-column v-if="canIssue" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'CLAIMED'" link type="primary" @click="handleIssue(row)">发放</el-button>
            <el-button v-if="row.status === 'CLAIMED' || row.status === 'PENDING_CLAIM'" link type="danger" @click="handleReject(row)">拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        style="margin-top:16px"
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/vip'
import { VIP_REWARD_TYPES, VIP_REWARD_STATUSES } from '@/constants/vip'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canIssue = computed(() => userStore.canWrite || userStore.role === 'FINANCE')
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, userId: '', rewardType: '', status: 'CLAIMED' })

async function loadData() {
  loading.value = true
  try {
    const params = { ...query, userId: query.userId || undefined }
    const res = await api.listVipRewards(params)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

async function handleIssue(row) {
  await api.issueVipReward(row.id)
  ElMessage.success('发放成功')
  loadData()
}

async function handleReject(row) {
  const { value } = await ElMessageBox.prompt('请输入拒绝原因', '拒绝礼金')
  await api.rejectVipReward(row.id, value)
  ElMessage.success('已拒绝')
  loadData()
}

onMounted(loadData)
</script>
