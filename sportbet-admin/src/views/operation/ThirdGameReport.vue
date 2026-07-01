<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">三方游戏报表</h2>
    </div>
    <div class="page-card">
      <el-menu :default-active="activePlatform" mode="horizontal" class="platform-menu" @select="onPlatformSelect">
        <el-menu-item v-for="p in THIRD_GAME_PLATFORMS" :key="p.value" :index="p.value">{{ p.label }}</el-menu-item>
      </el-menu>

      <div v-if="summary" class="summary-bar">
        <div class="summary-item"><span class="label">总投注</span><span class="value">{{ summary.totalBetAmount }}</span></div>
        <div class="summary-item"><span class="label">总有效投注</span><span class="value">{{ summary.totalValidBet }}</span></div>
        <div class="summary-item"><span class="label">总输赢</span><span class="value">{{ summary.totalWinLoss }}</span></div>
        <div class="summary-item"><span class="label">总返水</span><span class="value">{{ summary.totalRebate }}</span></div>
        <div class="summary-item"><span class="label">总人数</span><span class="value">{{ summary.totalUsers }}</span></div>
      </div>

      <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
        <el-form-item label="用户名"><el-input v-model="query.username" clearable style="width:120px" /></el-form-item>
        <el-form-item label="UID"><el-input v-model="query.userId" clearable style="width:120px" /></el-form-item>
        <el-form-item label="注单号"><el-input v-model="query.orderNo" clearable style="width:150px" /></el-form-item>
        <el-form-item label="开始时间"><el-date-picker v-model="query.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
        <el-form-item label="结束时间"><el-date-picker v-model="query.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.orderStatus" clearable style="width:110px">
            <el-option label="待结算" value="PENDING" /><el-option label="已结算" value="SETTLED" /><el-option label="已取消" value="CANCELLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
          <el-button @click="handleExport('csv')">导出CSV</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="username" label="用户名" width="110" />
        <el-table-column prop="userId" label="UID" width="100" />
        <el-table-column prop="gamePlatformLabel" label="游戏平台" width="120" />
        <el-table-column prop="gameName" label="游戏名称" min-width="140" />
        <el-table-column prop="orderNo" label="注单号" min-width="150" />
        <el-table-column prop="betAmount" label="投注金额" width="100" align="right" />
        <el-table-column prop="validBetAmount" label="有效投注" width="100" align="right" />
        <el-table-column prop="winLossAmount" label="输赢金额" width="100" align="right" />
        <el-table-column prop="rebateAmount" label="返水金额" width="100" align="right" />
        <el-table-column prop="orderStatus" label="状态" width="90" />
        <el-table-column prop="betTime" label="下注时间" min-width="160" />
        <el-table-column prop="settleTime" label="结算时间" min-width="160" />
      </el-table>
      <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" class="pagination" layout="total, prev, pager, next" :total="total" @current-change="loadData" />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as operationApi from '@/api/operation'
import { THIRD_GAME_PLATFORMS } from '@/constants/operation'

const activePlatform = ref('PP')
const query = reactive({ pageNum: 1, pageSize: 20, gamePlatform: 'PP', username: '', userId: '', orderNo: '', startTime: '', endTime: '', orderStatus: '' })
const records = ref([])
const summary = ref(null)
const total = ref(0)
const loading = ref(false)

function onPlatformSelect(platform) {
  activePlatform.value = platform
  query.gamePlatform = platform
  handleSearch()
}

async function loadData() {
  loading.value = true
  try {
    const res = await operationApi.listThirdGameBets({ ...query, userId: query.userId || undefined })
    const data = res.data.data ?? {}
    records.value = data.records ?? []
    summary.value = data.summary ?? null
    total.value = data.total ?? 0
  } finally { loading.value = false }
}

function handleSearch() { query.pageNum = 1; loadData() }

async function handleExport(format) {
  try {
    const res = await operationApi.exportThirdGameBets({ ...query, userId: query.userId || undefined }, format)
    const blob = new Blob([res.data], { type: 'text/csv;charset=utf-8' })
    const a = document.createElement('a')
    a.href = URL.createObjectURL(blob)
    a.download = 'third-game-bets.csv'
    a.click()
  } catch { ElMessage.error('导出失败') }
}

loadData()
</script>

<style scoped>
.platform-menu { margin-bottom: 16px; border-bottom: 1px solid var(--border-color); }
.summary-bar { display: flex; flex-wrap: wrap; gap: 20px; margin-bottom: 16px; padding: 12px; background: var(--bg-elevated); border-radius: 8px; }
.summary-item .label { display: block; font-size: 12px; color: var(--text-secondary); }
.summary-item .value { font-size: 18px; font-weight: 600; color: var(--color-primary); }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
