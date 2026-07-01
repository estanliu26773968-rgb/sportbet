<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">风险审核</h2>
      <p class="page-desc">风控引擎拦截案件的人工审核与放行</p>
    </div>

    <div class="page-card">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item label="业务类型">
          <el-select v-model="query.bizType" clearable>
            <el-option v-for="o in RISK_BIZ_TYPES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable>
            <el-option v-for="o in RISK_CASE_STATUSES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="loadData">查询</el-button></el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="caseNo" label="案件号" width="140" />
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="bizTypeLabel" label="业务类型" width="100" />
        <el-table-column prop="bizOrderNo" label="订单号" width="140" show-overflow-tooltip />
        <el-table-column prop="riskScore" label="评分" width="70" align="center">
          <template #default="{ row }">
            <el-tag :type="row.riskScore >= 80 ? 'danger' : row.riskScore >= 60 ? 'warning' : 'info'">{{ row.riskScore }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="decisionLabel" label="决策" width="80" />
        <el-table-column prop="hitRulesJson" label="命中规则" min-width="160" show-overflow-tooltip />
        <el-table-column prop="statusLabel" label="状态" width="90" />
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column v-if="canReview" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button link type="success" @click="handleReview(row, true)">通过</el-button>
              <el-button link type="danger" @click="handleReview(row, false)">拒绝</el-button>
            </template>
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

    <el-dialog v-model="reviewDialog" title="审核备注" width="420px">
      <el-form :model="reviewForm" label-width="80px">
        <el-form-item label="备注"><el-input v-model="reviewForm.remark" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewDialog = false">取消</el-button>
        <el-button type="primary" :loading="reviewing" @click="submitReview">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/riskControl'
import {
  RISK_BIZ_TYPES,
  RISK_CASE_DECISIONS,
  RISK_CASE_STATUSES,
  labelOf,
} from '@/constants/risk'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canReview = computed(() => userStore.canWrite)
const loading = ref(false)
const reviewing = ref(false)
const reviewDialog = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, userId: '', bizType: '', status: 'PENDING' })
const reviewForm = reactive({ id: null, approved: true, remark: '' })

async function loadData() {
  loading.value = true
  try {
    const params = {
      ...query,
      userId: query.userId || undefined,
      bizType: query.bizType || undefined,
      status: query.status || undefined,
    }
    const res = await api.listRiskCases(params)
    const list = res.data.data?.records ?? res.data.data ?? []
    records.value = list.map((row) => ({
      ...row,
      bizTypeLabel: row.bizTypeLabel ?? labelOf(RISK_BIZ_TYPES, row.bizType),
      decisionLabel: row.decisionLabel ?? labelOf(RISK_CASE_DECISIONS, row.decision),
      statusLabel: row.statusLabel ?? labelOf(RISK_CASE_STATUSES, row.status),
    }))
    total.value = res.data.data?.total ?? list.length
  } finally {
    loading.value = false
  }
}

function handleReview(row, approved) {
  reviewForm.id = row.id
  reviewForm.approved = approved
  reviewForm.remark = approved ? '审核通过' : '审核拒绝'
  reviewDialog.value = true
}

async function submitReview() {
  reviewing.value = true
  try {
    await api.reviewRiskCase(reviewForm.id, {
      approved: reviewForm.approved,
      remark: reviewForm.remark,
    })
    ElMessage.success(reviewForm.approved ? '已通过' : '已拒绝')
    reviewDialog.value = false
    loadData()
  } finally {
    reviewing.value = false
  }
}

onMounted(loadData)
</script>
