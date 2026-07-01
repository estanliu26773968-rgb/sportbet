<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">推荐鼓励金审核</h2>
      <p class="page-desc">用户领取后进入审核流程，通过后批量发放至钱包</p>
    </div>
    <div class="page-card">
      <div class="toolbar">
        <el-button v-if="canIssue" type="success" :disabled="!selectedIds.length" @click="handleBatchIssue">
          批量发放
        </el-button>
      </div>
      <el-form :model="query" inline class="search-form">
        <el-form-item label="用户名">
          <el-input v-model="query.username" clearable style="width: 120px" />
        </el-form-item>
        <el-form-item label="UID">
          <el-input v-model="query.userId" clearable style="width: 140px" />
        </el-form-item>
        <el-form-item label="档位">
          <el-input v-model="query.levelName" clearable style="width: 100px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable style="width: 120px">
            <el-option v-for="o in PROMOTION_REWARD_RECORD_STATUS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        </el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border @selection-change="onSelect">
        <el-table-column type="selection" width="48" />
        <el-table-column prop="username" label="用户名" width="110" />
        <el-table-column prop="userId" label="UID" width="120" />
        <el-table-column prop="levelName" label="档位" width="90" />
        <el-table-column prop="qualifiedCount" label="达标人数" width="90" align="center" />
        <el-table-column prop="totalTurnover" label="累计流水" width="110" align="right" />
        <el-table-column prop="rewardAmount" label="奖励金额" width="100" align="right" />
        <el-table-column prop="applyTime" label="申请时间" min-width="160" />
        <el-table-column prop="statusLabel" label="审核状态" width="100" />
        <el-table-column prop="auditorName" label="审核人" width="100" />
        <el-table-column prop="reviewTime" label="审核时间" min-width="160" />
        <el-table-column prop="issueTime" label="发放时间" min-width="160" />
        <el-table-column v-if="canWrite" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING_REVIEW'" link type="primary" @click="approve(row)">通过</el-button>
            <el-button v-if="row.status === 'PENDING_REVIEW'" link type="danger" @click="reject(row)">拒绝</el-button>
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
import { PROMOTION_REWARD_RECORD_STATUS } from '@/constants/promotionReward'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const canIssue = computed(() => ['ADMIN', 'OPERATOR', 'FINANCE'].includes(userStore.role?.toUpperCase()))

const query = reactive({
  pageNum: 1,
  pageSize: 20,
  username: '',
  userId: '',
  levelName: '',
  status: '',
})
const records = ref([])
const total = ref(0)
const loading = ref(false)
const selectedIds = ref([])

function onSelect(rows) {
  selectedIds.value = rows.map((r) => r.id)
}

async function loadData() {
  loading.value = true
  try {
    const params = { ...query }
    if (params.userId) params.userId = Number(params.userId)
    const res = await api.listPromotionRewardRecords(params)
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
  await api.approvePromotionReward({ id: row.id })
  ElMessage.success('审核通过')
  loadData()
}

async function reject(row) {
  const { value } = await ElMessageBox.prompt('请输入驳回原因', '审核拒绝', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
  })
  await api.rejectPromotionReward({ id: row.id, remark: value || '审核驳回' })
  ElMessage.success('已驳回')
  loadData()
}

async function handleBatchIssue() {
  const res = await api.batchIssuePromotionReward({ ids: selectedIds.value })
  ElMessage.success(`已发放 ${res.data.data?.issued ?? 0} 笔`)
  selectedIds.value = []
  loadData()
}

onMounted(loadData)
</script>
