<template>
  <div class="report-page">
    <header class="page-header">
      <div>
        <h1 class="page-title">个人报表</h1>
        <p class="page-desc">返水、活跃会员与第三方游戏数据汇总</p>
      </div>
      <el-button plain @click="$router.push('/profile')">返回个人中心</el-button>
    </header>

    <div class="report-card">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="返水报表" name="rebate" />
        <el-tab-pane label="活跃会员报表" name="activeMembers" />
        <el-tab-pane label="第三方游戏报表" name="thirdParty" />
      </el-tabs>

      <div class="filter-bar">
        <el-radio-group v-model="datePreset" size="small" @change="handlePresetChange">
          <el-radio-button v-for="item in datePresets" :key="item.key" :value="item.key">
            {{ item.label }}
          </el-radio-button>
        </el-radio-group>

        <div v-if="datePreset === 'custom'" class="custom-range">
          <el-date-picker
            v-model="customRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            size="small"
          />
        </div>

        <el-select
          v-if="activeTab === 'rebate'"
          v-model="productType"
          clearable
          placeholder="产品类型"
          size="small"
          style="width: 140px"
        >
          <el-option v-for="o in productOptions" :key="o.value" :label="o.label" :value="o.value" />
        </el-select>

        <template v-if="activeTab === 'thirdParty'">
          <el-select v-model="gamePlatform" clearable placeholder="游戏平台" size="small" style="width: 150px">
            <el-option v-for="o in platformOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
          <el-select v-model="gameCategory" clearable placeholder="游戏分类" size="small" style="width: 130px">
            <el-option v-for="o in categoryOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </template>

        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
      </div>

      <!-- 返水 -->
      <template v-if="activeTab === 'rebate'">
        <el-table v-loading="loading" :data="rebate.records" stripe border size="small">
          <el-table-column prop="productTypeLabel" label="产品类型" min-width="90" />
          <el-table-column prop="statDate" label="日期" min-width="110" />
          <el-table-column label="投注金额" min-width="110" align="right">
            <template #default="{ row }">{{ fmt(row.betAmount) }}</template>
          </el-table-column>
          <el-table-column label="有效投注" min-width="110" align="right">
            <template #default="{ row }">{{ fmt(row.validBetAmount) }}</template>
          </el-table-column>
          <el-table-column label="返水比例" min-width="90" align="right">
            <template #default="{ row }">{{ rate(row.rebateRate) }}</template>
          </el-table-column>
          <el-table-column label="应返水" min-width="100" align="right">
            <template #default="{ row }">{{ fmt(row.rebateAmount) }}</template>
          </el-table-column>
          <el-table-column label="已发放" min-width="100" align="right">
            <template #default="{ row }">{{ fmt(row.paidRebate) }}</template>
          </el-table-column>
          <el-table-column label="待发放" min-width="100" align="right">
            <template #default="{ row }">{{ fmt(row.pendingRebate) }}</template>
          </el-table-column>
        </el-table>
        <div class="summary-bar">
          <div v-for="item in rebateSummaryItems" :key="item.label" class="summary-item">
            <span class="label">{{ item.label }}</span>
            <span class="value">{{ item.value }}</span>
          </div>
        </div>
      </template>

      <!-- 活跃会员 -->
      <template v-else-if="activeTab === 'activeMembers'">
        <el-table v-loading="loading" :data="activeMembers.records" stripe border size="small">
          <el-table-column prop="statDate" label="日期" min-width="110" />
          <el-table-column prop="newMemberCount" label="新增会员" align="right" />
          <el-table-column prop="activeMemberCount" label="活跃会员" align="right" />
          <el-table-column prop="firstDepositCount" label="首充人数" align="right" />
          <el-table-column prop="betMemberCount" label="投注人数" align="right" />
          <el-table-column prop="depositMemberCount" label="充值人数" align="right" />
          <el-table-column label="总充值" min-width="110" align="right">
            <template #default="{ row }">{{ fmt(row.totalDeposit) }}</template>
          </el-table-column>
          <el-table-column label="总提现" min-width="110" align="right">
            <template #default="{ row }">{{ fmt(row.totalWithdraw) }}</template>
          </el-table-column>
          <el-table-column label="总投注" min-width="110" align="right">
            <template #default="{ row }">{{ fmt(row.totalBetAmount) }}</template>
          </el-table-column>
          <el-table-column label="总输赢" min-width="110" align="right">
            <template #default="{ row }">{{ fmt(row.totalWinLoss) }}</template>
          </el-table-column>
        </el-table>
        <div class="summary-bar">
          <div v-for="item in activeSummaryItems" :key="item.label" class="summary-item">
            <span class="label">{{ item.label }}</span>
            <span class="value">{{ item.value }}</span>
          </div>
        </div>
      </template>

      <!-- 第三方 -->
      <template v-else>
        <el-table v-loading="loading" :data="thirdParty.records" stripe border size="small">
          <el-table-column prop="gamePlatformLabel" label="平台" min-width="120" />
          <el-table-column prop="gameCategoryLabel" label="分类" min-width="80" />
          <el-table-column prop="gameName" label="游戏名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="orderNo" label="注单号" min-width="150" show-overflow-tooltip />
          <el-table-column label="投注" min-width="100" align="right">
            <template #default="{ row }">{{ fmt(row.betAmount) }}</template>
          </el-table-column>
          <el-table-column label="有效投注" min-width="100" align="right">
            <template #default="{ row }">{{ fmt(row.validBetAmount) }}</template>
          </el-table-column>
          <el-table-column label="输赢" min-width="100" align="right">
            <template #default="{ row }">{{ fmt(row.winLossAmount) }}</template>
          </el-table-column>
          <el-table-column label="返水" min-width="90" align="right">
            <template #default="{ row }">{{ fmt(row.rebateAmount) }}</template>
          </el-table-column>
          <el-table-column prop="orderStatusLabel" label="状态" min-width="80" />
          <el-table-column prop="gameTime" label="游戏时间" min-width="160" />
        </el-table>
        <div class="summary-bar">
          <div v-for="item in thirdPartySummaryItems" :key="item.label" class="summary-item">
            <span class="label">{{ item.label }}</span>
            <span class="value">{{ item.value }}</span>
          </div>
        </div>
      </template>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="currentTotal"
          layout="total, prev, pager, next"
          background
          small
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useReportStore } from '@/stores/report'
import { formatMoney } from '@/utils/format'

const reportStore = useReportStore()
const { activeTab, datePreset, customStart, customEnd, productType, gamePlatform, gameCategory, page, size, loading, rebate, activeMembers, thirdParty } = storeToRefs(reportStore)

const datePresets = [
  { key: 'today', label: '今日' },
  { key: 'yesterday', label: '昨日' },
  { key: 'week', label: '本周' },
  { key: 'month', label: '本月' },
  { key: 'lastMonth', label: '上月' },
  { key: 'custom', label: '自定义' },
]
const productOptions = [
  { value: 'SPORTS', label: '体育' },
  { value: 'LOTTERY', label: '彩票' },
  { value: 'LIVE', label: '真人' },
  { value: 'SLOT', label: '电子' },
  { value: 'CHESS', label: '棋牌' },
  { value: 'FISHING', label: '捕鱼' },
]
const platformOptions = [
  { value: 'EVOLUTION', label: 'Evolution' },
  { value: 'PRAGMATIC', label: 'Pragmatic Play' },
  { value: 'PG', label: 'PG' },
  { value: 'JDB', label: 'JDB' },
  { value: 'CQ9', label: 'CQ9' },
  { value: 'AG', label: 'AG' },
  { value: 'BBIN', label: 'BBIN' },
]
const categoryOptions = [
  { value: 'LIVE', label: '真人' },
  { value: 'SLOT', label: '电子' },
  { value: 'CHESS', label: '棋牌' },
  { value: 'FISHING', label: '捕鱼' },
  { value: 'LOTTERY', label: '彩票' },
]

const customRange = ref([])

watch(customRange, (val) => {
  if (Array.isArray(val) && val.length === 2) {
    customStart.value = val[0]
    customEnd.value = val[1]
  }
})

const currentTotal = computed(() => {
  if (activeTab.value === 'rebate') return rebate.value.total
  if (activeTab.value === 'activeMembers') return activeMembers.value.total
  return thirdParty.value.total
})

const fmt = (v) => formatMoney(v, 'CNY')
const rate = (v) => `${((Number(v) || 0) * 100).toFixed(2)}%`

const rebateSummaryItems = computed(() => {
  const s = rebate.value.summary || {}
  return [
    { label: '总投注', value: fmt(s.totalBetAmount) },
    { label: '总有效投注', value: fmt(s.totalValidBet) },
    { label: '总返水', value: fmt(s.totalRebateAmount) },
    { label: '已发放', value: fmt(s.totalPaidRebate) },
    { label: '待发放', value: fmt(s.totalPendingRebate) },
  ]
})
const activeSummaryItems = computed(() => {
  const s = activeMembers.value.summary || {}
  return [
    { label: '累计新增', value: s.totalNewMembers ?? 0 },
    { label: '累计活跃', value: s.totalActiveMembers ?? 0 },
    { label: '累计充值', value: fmt(s.totalDeposit) },
    { label: '累计投注', value: fmt(s.totalBetAmount) },
  ]
})
const thirdPartySummaryItems = computed(() => {
  const s = thirdParty.value.summary || {}
  return [
    { label: '总投注', value: fmt(s.totalBetAmount) },
    { label: '总有效投注', value: fmt(s.totalValidBet) },
    { label: '总输赢', value: fmt(s.totalWinLoss) },
    { label: '总返水', value: fmt(s.totalRebateAmount) },
  ]
})

function handleTabChange(name) {
  reportStore.setTab(name)
  reportStore.fetchCurrentTab()
}
function handlePresetChange() {
  reportStore.setDatePreset(datePreset.value)
}
function handleSearch() {
  reportStore.setFilters({ productType: productType.value, gamePlatform: gamePlatform.value, gameCategory: gameCategory.value })
  reportStore.fetchCurrentTab()
}
function handlePageChange(p) {
  reportStore.setPage(p)
  reportStore.fetchCurrentTab()
}

onMounted(() => reportStore.fetchCurrentTab())
</script>

<style scoped lang="scss">
.report-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}
.page-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
}
.page-desc {
  margin: 0;
  color: var(--text-secondary);
  font-size: 14px;
}
.report-card {
  padding: 16px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
}
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
}
.custom-range {
  min-width: 260px;
}
.summary-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
  padding: 12px;
  background: var(--bg-elevated);
  border-radius: 8px;
}
.summary-item {
  min-width: 140px;
  .label {
    display: block;
    font-size: 12px;
    color: var(--text-secondary);
  }
  .value {
    font-size: 16px;
    font-weight: 600;
    color: var(--color-primary);
  }
}
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
