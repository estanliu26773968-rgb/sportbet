<template>
  <view class="msg-page">
    <view class="tabs">
      <view
        v-for="tab in tabs"
        :key="tab.value"
        class="tab-item"
        :class="{ active: activeTab === tab.value }"
        @click="switchTab(tab.value)"
      >
        {{ tab.label }}
        <text v-if="tab.count > 0" class="badge">{{ tab.count > 99 ? '99+' : tab.count }}</text>
      </view>
    </view>

    <view v-if="loading" class="loading-hint">加载中...</view>
    <view v-else-if="!messages.length" class="empty-hint">暂无消息</view>

    <view v-else class="msg-list">
      <view
        v-for="item in messages"
        :key="item.id"
        class="msg-card"
        :class="{ unread: item.readStatus === 0 }"
        @click="openDetail(item)"
      >
        <view class="msg-head">
          <text class="msg-type">{{ item.messageTypeLabel }}</text>
          <text class="msg-time">{{ fmtTime(item.createTime) }}</text>
        </view>
        <text class="msg-title">{{ item.title }}</text>
        <text class="msg-preview">{{ preview(item.content) }}</text>
        <view v-if="item.readStatus === 0" class="unread-dot" />
      </view>
    </view>

    <view v-if="detail" class="detail-mask" @click="closeDetail">
      <view class="detail-panel" @click.stop>
        <text class="detail-title">{{ detail.title }}</text>
        <text class="detail-meta">{{ detail.messageTypeLabel }} · {{ fmtTime(detail.createTime) }}</text>
        <text class="detail-content">{{ detail.content }}</text>
        <button class="detail-btn" @click="closeDetail">关闭</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { messageApi, useUserStore } from '@sportbet/shared'

const userStore = useUserStore()
const loading = ref(false)
const messages = ref([])
const unread = ref({ total: 0, byType: {} })
const activeTab = ref('')
const detail = ref(null)

const tabs = computed(() => [
  { value: '', label: '全部', count: unread.value.total || 0 },
  { value: 'SYSTEM', label: '系统', count: unread.value.byType?.SYSTEM || 0 },
  { value: 'FINANCE', label: '资金', count: unread.value.byType?.FINANCE || 0 },
  { value: 'PROMOTION', label: '活动', count: unread.value.byType?.PROMOTION || 0 },
  { value: 'RISK', label: '风控', count: unread.value.byType?.RISK || 0 },
])

function fmtTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').slice(0, 16)
}

function preview(text) {
  if (!text) return ''
  return text.length > 60 ? text.slice(0, 60) + '...' : text
}

async function loadUnread() {
  const res = await messageApi.getUnreadCount()
  unread.value = res.data?.data ?? res.data ?? { total: 0, byType: {} }
}

async function loadMessages() {
  if (!userStore.isLogin) {
    uni.reLaunch({ url: '/pages/auth/login' })
    return
  }
  loading.value = true
  try {
    const params = { page: 1, pageSize: 50 }
    if (activeTab.value) params.messageType = activeTab.value
    const res = await messageApi.getInbox(params)
    const data = res.data?.data ?? res.data
    messages.value = data?.list ?? data?.records ?? []
    await loadUnread()
  } finally {
    loading.value = false
    uni.stopPullDownRefresh()
  }
}

function switchTab(value) {
  activeTab.value = value
  loadMessages()
}

async function openDetail(item) {
  const res = await messageApi.getMessageDetail(item.id)
  detail.value = res.data?.data ?? res.data ?? item
  if (item.readStatus === 0) {
    await messageApi.markMessageRead(item.id)
    item.readStatus = 1
    await loadUnread()
  }
}

function closeDetail() {
  detail.value = null
}

onShow(loadMessages)
onMounted(loadMessages)
onPullDownRefresh(loadMessages)
</script>

<style scoped>
.msg-page { min-height: 100vh; background: #0f1115; padding: 24rpx; }
.tabs { display: flex; gap: 12rpx; overflow-x: auto; margin-bottom: 24rpx; }
.tab-item {
  flex-shrink: 0; padding: 12rpx 24rpx; border-radius: 999rpx;
  background: #1a1d24; color: #9a9aa8; font-size: 26rpx; position: relative;
}
.tab-item.active { background: #2a2418; color: #d4af37; }
.badge {
  margin-left: 8rpx; background: #e74c3c; color: #fff; font-size: 20rpx;
  padding: 2rpx 10rpx; border-radius: 999rpx;
}
.loading-hint, .empty-hint { text-align: center; color: #9a9aa8; padding: 80rpx 0; }
.msg-card {
  background: #1a1d24; border-radius: 16rpx; padding: 24rpx; margin-bottom: 16rpx;
  position: relative; border: 1rpx solid #252830;
}
.msg-card.unread { border-color: #d4af3744; }
.msg-head { display: flex; justify-content: space-between; margin-bottom: 8rpx; }
.msg-type { color: #d4af37; font-size: 24rpx; }
.msg-time { color: #6a6a78; font-size: 22rpx; }
.msg-title { display: block; color: #fff; font-size: 30rpx; font-weight: 600; margin-bottom: 8rpx; }
.msg-preview { display: block; color: #9a9aa8; font-size: 26rpx; line-height: 1.5; }
.unread-dot {
  position: absolute; top: 24rpx; right: 24rpx; width: 14rpx; height: 14rpx;
  background: #e74c3c; border-radius: 50%;
}
.detail-mask {
  position: fixed; inset: 0; background: rgba(0,0,0,.6);
  display: flex; align-items: flex-end; z-index: 100;
}
.detail-panel {
  width: 100%; background: #1a1d24; border-radius: 24rpx 24rpx 0 0;
  padding: 40rpx 32rpx; max-height: 70vh;
}
.detail-title { display: block; color: #fff; font-size: 34rpx; font-weight: 600; }
.detail-meta { display: block; color: #9a9aa8; font-size: 24rpx; margin: 12rpx 0 24rpx; }
.detail-content { display: block; color: #ddd; font-size: 28rpx; line-height: 1.6; white-space: pre-wrap; }
.detail-btn { margin-top: 32rpx; background: #d4af37; color: #0f1115; border: none; border-radius: 12rpx; }
</style>
