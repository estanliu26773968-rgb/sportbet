<template>
  <view class="list-page">
    <view class="page-head">
      <text class="title">21点</text>
      <text class="desc">二十一点桌台 · 限红与在线人数</text>
    </view>

    <view v-if="loading" class="loading-wrap">
      <uni-load-more status="loading" />
    </view>

    <view v-else-if="tables.length" class="table-list">
      <view
        v-for="table in tables"
        :key="table.tableId"
        class="table-card"
        @click="enterTable(table)"
      >
        <view class="table-card__head">
          <text class="table-name">{{ table.tableName }}</text>
          <text class="table-status">{{ table.statusDesc || '开放' }}</text>
        </view>
        <text class="table-meta">限红 {{ formatMoney(table.minBet) }} - {{ formatMoney(table.maxBet) }}</text>
        <text class="table-meta">在线 {{ table.onlinePlayers ?? 0 }} 人</text>
        <button class="enter-btn" size="mini">进入桌台</button>
      </view>
    </view>

    <view v-else class="empty">暂无21点桌台数据</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore, formatMoney } from '@sportbet/shared'
import * as casinoApi from '@/api/casino.js'

const userStore = useUserStore()
const tables = ref([])
const loading = ref(false)

async function loadTables() {
  loading.value = true
  try {
    const res = await casinoApi.listTables()
    tables.value = (res.data.data || []).filter((t) => t.gameType === 'BLACKJACK')
  } finally {
    loading.value = false
  }
}

function enterTable(table) {
  uni.navigateTo({ url: `/pages/blackjack/play?tableId=${table.tableId}` })
}

onShow(() => {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  loadTables()
})
</script>

<style scoped lang="scss">
.list-page {
  min-height: 100vh;
  padding: 24rpx;
  background: var(--bg-page, #0f1115);
}

.page-head {
  margin-bottom: 24rpx;
}

.title {
  display: block;
  font-size: 40rpx;
  font-weight: 700;
  color: var(--text-primary);
}

.desc {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: var(--text-secondary);
}

.table-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.table-card {
  padding: 24rpx;
  background: var(--bg-elevated);
  border-radius: 16rpx;
  border: 1px solid rgba(255, 255, 255, 0.06);
}

.table-card__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12rpx;
}

.table-name {
  font-size: 32rpx;
  font-weight: 600;
  color: var(--text-primary);
}

.table-status {
  font-size: 22rpx;
  color: var(--color-primary);
}

.table-meta {
  display: block;
  font-size: 24rpx;
  color: var(--text-secondary);
  margin-bottom: 4rpx;
}

.enter-btn {
  margin-top: 16rpx;
  background: var(--color-primary);
  color: #0a0f0a;
}

.loading-wrap,
.empty {
  padding: 80rpx;
  text-align: center;
  color: var(--text-secondary);
}
</style>
