<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">推荐奖励风控审核</h2>
      <p class="page-desc">刷奖励异常用户审核，支持通过、拒绝、拉黑</p>
    </div>
    <div class="page-card">
      <el-form :model="query" inline class="search-form">
        <el-form-item label="用户名"><el-input v-model="query.username" clearable style="width:120px" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable style="width:120px">
            <el-option v-for="o in PROMOTION_REWARD_RISK_STATUS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="username" label="用户名" width="110" />
        <el-table-column prop="userId" label="UID" width="120" />
        <el-table-column prop="activityName" label="活动" width="120" />
        <el-table-column prop="riskTypeLabel" label="异常类型" width="110" />
        <el-table-column prop="riskReason" label="异常原因" min-width="180" show-overflow-tooltip />
        <el-table-column prop="relatedAccountCount" label="关联账号" width="90" align="center" />
        <el-table-column prop="deviceCount" label="设备数" width="80" align="center" />
        <el-table-column prop="ipCount" label="IP数" width="70" align="center" />
        <el-table-column prop="statusLabel" label="审核状态" width="90" />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column v-if="canWrite" label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" link type="primary" @click="approve(row)">通过</el-button>
            <el-button v-if="row.status === 'PENDING'" link type="danger" @click="reject(row)">拒绝</el-button>
            <el-button v-if="row.status === 'PENDING'" link type="warning" @click="blacklist(row)">拉黑</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        class="pagination"
        layout="total, prev, pager, next"
        :total="total"
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/promotionReward'
import { PROMOTION_REWARD_RISK_STATUS } from '@/constants/promotionReward'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)

const query = reactive({ pageNum: 1, pageSize: 20, username: '', status: '' })
const records = ref([])
const total = ref(0)
const loading = ref(false)

async function loadData() {
  loading.value = true
  try {
    const res = await api.listRiskRecords(query)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  loadData()
}

async function approve(row) {
  await api.approveRisk({ id: row.id })
  ElMessage.success('已通过')
  loadData()
}

async function reject(row) {
  const { value } = await ElMessageBox.prompt('请输入拒绝原因', '拒绝', { confirmButtonText: '确定', cancelButtonText: '取消' })
  await api.rejectRisk({ id: row.id, remark: value || '风控拒绝' })
  ElMessage.success('已拒绝')
  loadData()
}

async function blacklist(row) {
  const { value } = await ElMessageBox.prompt('请输入拉黑原因', '拉黑', { confirmButtonText: '确定', cancelButtonText: '取消' })
  await api.blacklistRisk({ id: row.id, remark: value || '风控拉黑' })
  ElMessage.success('已拉黑')
  loadData()
}

onMounted(loadData)
</script>
