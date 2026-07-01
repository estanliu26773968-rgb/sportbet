<template>
  <view class="report-page">
    <view class="tabs">
      <view
        v-for="tab in tabs"
        :key="tab.key"
        class="tab-item"
        :class="{ active: reportStore.activeTab === tab.key }"
        @click="switchTab(tab.key)"
      >
        {{ tab.label }}
      </view>
    </view>

    <scroll-view scroll-x class="preset-scroll">
      <view class="preset-row">
        <view
          v-for="p in datePresets"
          :key="p.key"
          class="preset-chip"
          :class="{ active: reportStore.datePreset === p.key }"
          @click="setPreset(p.key)"
        >
          {{ p.label }}
        </view>
      </view>
    </scroll-view>

    <view v-if="reportStore.datePreset === 'custom'" class="custom-row">
      <picker mode="date" :value="reportStore.customStart" @change="onStartChange">
        <view class="date-pill">{{ reportStore.customStart || '开始日期' }}</view>
      </picker>
      <text class="sep">至</text>
      <picker mode="date" :value="reportStore.customEnd" @change="onEndChange">
        <view class="date-pill">{{ reportStore.customEnd || '结束日期' }}</view>
      </picker>
    </view>

    <view v-if="reportStore.activeTab === 'rebate'" class="filter-row">
      <picker :range="productLabels" @change="onProductChange">
        <view class="filter-pill">{{ currentProductLabel }}</view>
      </picker>
    </view>

    <view v-if="reportStore.activeTab === 'thirdParty'" class="filter-row">
      <picker :range="platformLabels" @change="onPlatformChange">
        <view class="filter-pill">{{ currentPlatformLabel }}</view>
      </picker>
      <picker :range="categoryLabels" @change="onCategoryChange">
        <view class="filter-pill">{{ currentCategoryLabel }}</view>
      </picker>
    </view>

    <button class="btn-search" :loading="reportStore.loading" @click="handleSearch">查询</button>

    <!-- 汇总卡片 -->
    <view class="summary-card">
      <view v-for="item in summaryItems" :key="item.label" class="summary-cell">
        <text class="sum-label">{{ item.label }}</text>
        <text class="sum-value">{{ item.value }}</text>
      </view>
    </view>

    <!-- 列表 -->
    <view v-if="reportStore.loading && !listRecords.length" class="loading-tip">加载中…</view>
    <view v-else-if="!listRecords.length" class="empty-tip">暂无数据</view>

    <view v-for="(row, idx) in listRecords" :key="idx" class="record-card">
      <template v-if="reportStore.activeTab === 'rebate'">
        <view class="row-title">{{ row.productTypeLabel || row.productType }}</view>
        <view class="row-meta">{{ row.statDate }}</view>
        <view class="row-line"><text>投注</text><text>{{ fmt(row.betAmount) }}</text></view>
        <view class="row-line"><text>有效投注</text><text>{{ fmt(row.validBetAmount) }}</text></view>
        <view class="row-line"><text>应返水</text><text class="highlight">{{ fmt(row.rebateAmount) }}</text></view>
        <view class="row-line"><text>已发放 / 待发放</text><text>{{ fmt(row.paidRebate) }} / {{ fmt(row.pendingRebate) }}</text></view>
      </template>

      <template v-else-if="reportStore.activeTab === 'activeMembers'">
        <view class="row-title">{{ row.statDate }}</view>
        <view class="row-line"><text>新增 / 活跃</text><text>{{ row.newMemberCount }} / {{ row.activeMemberCount }}</text></view>
        <view class="row-line"><text>首充 / 投注 / 充值人数</text><text>{{ row.firstDepositCount }} / {{ row.betMemberCount }} / {{ row.depositMemberCount }}</text></view>
        <view class="row-line"><text>充值 / 提现</text><text>{{ fmt(row.totalDeposit) }} / {{ fmt(row.totalWithdraw) }}</text></view>
        <view class="row-line"><text>投注 / 输赢</text><text>{{ fmt(row.totalBetAmount) }} / {{ fmt(row.totalWinLoss) }}</text></view>
      </template>

      <template v-else>
        <view class="row-title">{{ row.gameName }}</view>
        <view class="row-meta">{{ row.gamePlatformLabel }} · {{ row.gameCategoryLabel }}</view>
        <view class="row-line"><text>注单号</text><text>{{ row.orderNo }}</text></view>
        <view class="row-line"><text>投注 / 有效</text><text>{{ fmt(row.betAmount) }} / {{ fmt(row.validBetAmount) }}</text></view>
        <view class="row-line"><text>输赢 / 返水</text><text>{{ fmt(row.winLossAmount) }} / {{ fmt(row.rebateAmount) }}</text></view>
        <view class="row-line"><text>状态 / 时间</text><text>{{ row.orderStatusLabel }} · {{ row.gameTime }}</text></view>
      </template>
    </view>

    <view v-if="hasMore" class="load-more" @click="loadMore">加载更多</view>
  </view>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import {
  useReportStore,
  formatMoney,
  DATE_PRESETS,
  REPORT_TABS,
  PRODUCT_TYPE_OPTIONS,
  GAME_PLATFORM_OPTIONS,
  GAME_CATEGORY_OPTIONS,
} from '@sportbet/shared'

const reportStore = useReportStore()
const tabs = REPORT_TABS
const datePresets = DATE_PRESETS

const productLabels = PRODUCT_TYPE_OPTIONS.map((o) => o.label)
const platformLabels = GAME_PLATFORM_OPTIONS.map((o) => o.label)
const categoryLabels = GAME_CATEGORY_OPTIONS.map((o) => o.label)

const fmt = (v) => formatMoney(v, 'CNY')

const listRecords = computed(() => {
  if (reportStore.activeTab === 'rebate') return reportStore.rebate.records
  if (reportStore.activeTab === 'activeMembers') return reportStore.activeMembers.records
  return reportStore.thirdParty.records
})

const currentSummary = computed(() => {
  if (reportStore.activeTab === 'rebate') return reportStore.rebate.summary
  if (reportStore.activeTab === 'activeMembers') return reportStore.activeMembers.summary
  return reportStore.thirdParty.summary
})

const summaryItems = computed(() => {
  const s = currentSummary.value || {}
  if (reportStore.activeTab === 'rebate') {
    return [
      { label: '总投注', value: fmt(s.totalBetAmount) },
      { label: '总有效投注', value: fmt(s.totalValidBet) },
      { label: '总返水', value: fmt(s.totalRebateAmount) },
      { label: '已发放', value: fmt(s.totalPaidRebate) },
      { label: '待发放', value: fmt(s.totalPendingRebate) },
    ]
  }
  if (reportStore.activeTab === 'activeMembers') {
    return [
      { label: '累计新增', value: s.totalNewMembers ?? 0 },
      { label: '累计活跃', value: s.totalActiveMembers ?? 0 },
      { label: '累计充值', value: fmt(s.totalDeposit) },
      { label: '累计投注', value: fmt(s.totalBetAmount) },
    ]
  }
  return [
    { label: '总投注', value: fmt(s.totalBetAmount) },
    { label: '总有效投注', value: fmt(s.totalValidBet) },
    { label: '总输赢', value: fmt(s.totalWinLoss) },
    { label: '总返水', value: fmt(s.totalRebateAmount) },
  ]
})

const hasMore = computed(() => {
  const total = reportStore.activeTab === 'rebate'
    ? reportStore.rebate.total
    : reportStore.activeTab === 'activeMembers'
      ? reportStore.activeMembers.total
      : reportStore.thirdParty.total
  return listRecords.value.length < total
})

const currentProductLabel = computed(() => {
  const hit = PRODUCT_TYPE_OPTIONS.find((o) => o.value === reportStore.productType)
  return hit?.label || '全部产品'
})
const currentPlatformLabel = computed(() => {
  const hit = GAME_PLATFORM_OPTIONS.find((o) => o.value === reportStore.gamePlatform)
  return hit?.label || '全部平台'
})
const currentCategoryLabel = computed(() => {
  const hit = GAME_CATEGORY_OPTIONS.find((o) => o.value === reportStore.gameCategory)
  return hit?.label || '全部分类'
})

function switchTab(key) {
  reportStore.setTab(key)
  reportStore.fetchCurrentTab()
}
function setPreset(key) {
  reportStore.setDatePreset(key)
}
function onStartChange(e) {
  reportStore.setFilters({ customStart: e.detail.value })
}
function onEndChange(e) {
  reportStore.setFilters({ customEnd: e.detail.value })
}
function onProductChange(e) {
  const opt = PRODUCT_TYPE_OPTIONS[e.detail.value]
  reportStore.setFilters({ productType: opt?.value || '' })
}
function onPlatformChange(e) {
  const opt = GAME_PLATFORM_OPTIONS[e.detail.value]
  reportStore.setFilters({ gamePlatform: opt?.value || '' })
}
function onCategoryChange(e) {
  const opt = GAME_CATEGORY_OPTIONS[e.detail.value]
  reportStore.setFilters({ gameCategory: opt?.value || '' })
}
function handleSearch() {
  reportStore.setPage(1)
  reportStore.fetchCurrentTab()
}
async function loadMore() {
  await reportStore.loadMoreCurrent()
}

onMounted(() => reportStore.fetchCurrentTab())

onPullDownRefresh(async () => {
  reportStore.setPage(1)
  await reportStore.fetchCurrentTab()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (hasMore.value) loadMore()
})
</script>

<style scoped lang="scss">
.report-page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}
.tabs {
  display: flex;
  background: var(--bg-card);
  border-radius: 16rpx;
  overflow: hidden;
  margin-bottom: 20rpx;
}
.tab-item {
  flex: 1;
  text-align: center;
  padding: 20rpx 8rpx;
  font-size: 26rpx;
  color: var(--text-secondary);
  &.active {
    color: var(--color-primary);
    font-weight: 600;
    background: rgba(0, 230, 118, 0.08);
  }
}
.preset-scroll {
  white-space: nowrap;
  margin-bottom: 16rpx;
}
.preset-row {
  display: inline-flex;
  gap: 12rpx;
}
.preset-chip {
  padding: 12rpx 24rpx;
  border-radius: 999rpx;
  background: var(--bg-card);
  font-size: 24rpx;
  color: var(--text-secondary);
  &.active {
    background: rgba(0, 230, 118, 0.15);
    color: var(--color-primary);
  }
}
.custom-row, .filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-bottom: 16rpx;
  align-items: center;
}
.date-pill, .filter-pill {
  padding: 12rpx 20rpx;
  background: var(--bg-card);
  border-radius: 12rpx;
  font-size: 24rpx;
}
.sep {
  color: var(--text-secondary);
  font-size: 24rpx;
}
.btn-search {
  margin-bottom: 20rpx;
  background: var(--color-primary);
  color: #0d0d18;
  border-radius: 12rpx;
  font-size: 28rpx;
}
.summary-card {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  padding: 20rpx;
  background: var(--bg-card);
  border-radius: 16rpx;
  margin-bottom: 20rpx;
}
.summary-cell {
  min-width: 40%;
  .sum-label {
    display: block;
    font-size: 22rpx;
    color: var(--text-secondary);
  }
  .sum-value {
    font-size: 28rpx;
    font-weight: 600;
    color: var(--color-primary);
  }
}
.record-card {
  background: var(--bg-card);
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
  border: 1px solid var(--border-color);
}
.row-title {
  font-size: 30rpx;
  font-weight: 600;
  margin-bottom: 8rpx;
}
.row-meta {
  font-size: 22rpx;
  color: var(--text-secondary);
  margin-bottom: 12rpx;
}
.row-line {
  display: flex;
  justify-content: space-between;
  font-size: 24rpx;
  padding: 6rpx 0;
  color: var(--text-secondary);
  .highlight {
    color: var(--color-primary);
  }
}
.loading-tip, .empty-tip {
  text-align: center;
  padding: 40rpx;
  color: var(--text-secondary);
  font-size: 26rpx;
}
.load-more {
  text-align: center;
  padding: 24rpx;
  color: var(--color-primary);
  font-size: 26rpx;
}
</style>
