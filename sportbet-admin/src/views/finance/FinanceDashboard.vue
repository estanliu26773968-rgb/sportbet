<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">财务中心</h2>
      <p class="page-desc">平台资金概览与待办事项</p>
    </div>
    <el-row v-loading="loading" :gutter="16">
      <el-col :span="6"><div class="stat-card"><div class="stat-label">今日充值</div><div class="stat-value">{{ fmt(dash.todayRecharge) }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-label">今日提现</div><div class="stat-value">{{ fmt(dash.todayWithdraw) }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-label">今日GGR</div><div class="stat-value gold">{{ fmt(dash.todayGgr) }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-label">本月利润</div><div class="stat-value gold">{{ fmt(dash.monthProfit) }}</div></div></el-col>
    </el-row>
    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="6"><div class="stat-card warn"><div class="stat-label">待审充值</div><div class="stat-value">{{ dash.pendingRechargeAudit ?? 0 }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card warn"><div class="stat-label">待审提现</div><div class="stat-value">{{ dash.pendingWithdrawAudit ?? 0 }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card warn"><div class="stat-label">待审批调账</div><div class="stat-value">{{ dash.pendingManualAdjust ?? 0 }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card danger"><div class="stat-label">风险告警</div><div class="stat-value">{{ dash.activeRiskAlerts ?? 0 }}</div></div></el-col>
    </el-row>
    <div class="page-card" style="margin-top:16px">
      <p>大额阈值：充值 ≥ {{ fmt(dash.largeRechargeThreshold) }} / 提现 ≥ {{ fmt(dash.largeWithdrawThreshold) }}</p>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as api from '@/api/finance'

const loading = ref(false)
const dash = reactive({})

function fmt(v) { return v == null ? '0.00' : Number(v).toFixed(2) }

async function load() {
  loading.value = true
  try {
    const res = await api.getFinanceDashboard()
    Object.assign(dash, res.data.data ?? {})
  } finally { loading.value = false }
}

onMounted(load)
</script>

<style scoped>
.stat-card { background:#1a1d24; border-radius:8px; padding:20px; }
.stat-label { color:#9a9aa8; font-size:13px; }
.stat-value { font-size:24px; font-weight:700; margin-top:8px; }
.gold { color:#d4af37; }
.warn .stat-value { color:#e6a23c; }
.danger .stat-value { color:#f56c6c; }
</style>
