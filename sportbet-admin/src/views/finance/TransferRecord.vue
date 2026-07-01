<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">三方转账记录</h2>
      <p class="page-desc">用户与第三方游戏平台资金流转</p>
    </div>
    <div class="page-card">
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="username" label="用户名" width="100" />
        <el-table-column prop="userId" label="UID" width="120" />
        <el-table-column prop="platform" label="平台" width="80" />
        <el-table-column prop="directionLabel" label="方向" width="80" />
        <el-table-column prop="amount" label="金额" width="110" align="right" />
        <el-table-column prop="relatedOrderNo" label="关联单号" width="160" />
        <el-table-column prop="status" label="状态" width="80" />
        <el-table-column prop="transferTime" label="时间" width="160" />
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
const query = reactive({ page: 1, pageSize: 20 })

async function load() {
  loading.value = true
  try {
    const res = await api.listFinanceTransfers(query)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

onMounted(load)
</script>
