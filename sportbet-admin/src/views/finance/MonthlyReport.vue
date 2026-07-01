<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">财务月报</h2>
      <p class="page-desc">月度充值/提现/流水/GGR/利润及各项支出</p>
    </div>
    <div class="page-card">
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="reportMonth" label="月份" width="100" />
        <el-table-column prop="totalRecharge" label="月充值" width="120" align="right" />
        <el-table-column prop="totalWithdraw" label="月提现" width="120" align="right" />
        <el-table-column prop="totalTurnover" label="月流水" width="120" align="right" />
        <el-table-column prop="platformGgr" label="月GGR" width="120" align="right" />
        <el-table-column prop="platformNetProfit" label="月利润" width="120" align="right" />
        <el-table-column prop="agentCommission" label="代理佣金" width="110" align="right" />
        <el-table-column prop="vipReward" label="VIP礼金" width="110" align="right" />
        <el-table-column prop="activityReward" label="活动奖励" width="110" align="right" />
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
    const res = await api.listFinanceMonthlyReports(query)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

onMounted(load)
</script>
