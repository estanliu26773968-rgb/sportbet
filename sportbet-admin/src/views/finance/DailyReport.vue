<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">财务日报</h2>
      <p class="page-desc">每日充值/提现/投注/GGR/净利润，按业务拆分</p>
    </div>
    <div class="page-card">
      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="reportDate" label="日期" width="110" />
        <el-table-column prop="totalRecharge" label="总充值" width="110" align="right" />
        <el-table-column prop="totalWithdraw" label="总提现" width="110" align="right" />
        <el-table-column prop="rechargeUserCount" label="充值人数" width="90" align="right" />
        <el-table-column prop="withdrawUserCount" label="提现人数" width="90" align="right" />
        <el-table-column prop="totalBetAmount" label="总投注" width="110" align="right" />
        <el-table-column prop="platformGgr" label="平台GGR" width="110" align="right" />
        <el-table-column prop="platformNetProfit" label="净利润" width="110" align="right" />
        <el-table-column prop="sportBet" label="体育投注" width="100" align="right" />
        <el-table-column prop="liveBet" label="真人投注" width="100" align="right" />
        <el-table-column prop="slotBet" label="电子投注" width="100" align="right" />
        <el-table-column prop="lotteryBet" label="彩票投注" width="100" align="right" />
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
    const res = await api.listFinanceDailyReports(query)
    records.value = res.data.data?.records ?? []
    total.value = res.data.data?.total ?? 0
  } finally { loading.value = false }
}

onMounted(load)
</script>
