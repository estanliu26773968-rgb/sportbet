<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">VIP风控审核</h2>
      <p class="page-desc">同IP/同设备/异常投注等风控拦截与解除</p>
    </div>

    <div class="page-card">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item label="风控类型">
          <el-select v-model="query.riskType" clearable>
            <el-option v-for="o in VIP_RISK_TYPES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable>
            <el-option label="待审核" value="PENDING" />
            <el-option label="已确认" value="APPROVED" />
            <el-option label="已解除" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="loadData">查询</el-button></el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="riskTypeLabel" label="类型" width="110" />
        <el-table-column prop="riskReason" label="原因" min-width="200" />
        <el-table-column prop="relatedCount" label="关联数" width="80" align="right" />
        <el-table-column prop="statusLabel" label="状态" width="90" />
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column v-if="canIssue" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING'">
              <el-button link type="danger" @click="handleReview(row, true)">确认限制</el-button>
              <el-button link type="primary" @click="handleReview(row, false)">解除限制</el-button>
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
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/vip'
import { VIP_RISK_TYPES } from '@/constants/vip'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canIssue = computed(() => userStore.canWrite)
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, userId: '', riskType: '', status: 'PENDING' })

async function loadData() {
  loading.value = true
  try {
    const params = { ...query, userId: query.userId || undefined }
    const res = await api.listVipRisks(params)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

async function handleReview(row, approved) {
  await api.reviewVipRisk(row.id, approved, approved ? '确认风控限制' : '解除限制')
  ElMessage.success(approved ? '已确认限制' : '已解除限制')
  loadData()
}

onMounted(loadData)
</script>
