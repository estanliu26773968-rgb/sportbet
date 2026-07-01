<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">财务流水总账</h2>
      <p class="page-desc">基于 wallet_ledger 的平台资金流水总览</p>
    </div>
    <div class="page-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="用户ID"><el-input v-model="query.userId" clearable /></el-form-item>
        <el-form-item><el-button type="primary" @click="load">查询</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="ledger_no" label="流水号" width="160" />
        <el-table-column prop="user_id" label="UID" width="120" />
        <el-table-column prop="biz_type" label="业务类型" width="120" />
        <el-table-column prop="biz_order_no" label="业务单号" width="150" />
        <el-table-column prop="direction" label="方向" width="80" />
        <el-table-column prop="amount" label="金额" width="110" align="right" />
        <el-table-column prop="remark" label="备注" min-width="140" />
        <el-table-column prop="created_at" label="时间" width="160" />
      </el-table>
      <el-pagination v-model:current-page="query.page" :total="total" layout="total, prev, pager, next" style="margin-top:16px" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as api from '@/api/finance'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, userId: '' })

async function load() {
  loading.value = true
  try {
    const params = { ...query, userId: query.userId || undefined }
    const res = await api.listFinanceLedger(params)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

onMounted(load)
</script>
