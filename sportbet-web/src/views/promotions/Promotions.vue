<template>
  <div class="casino-page">
    <header class="page-header">
      <h1 class="page-title">促销活动</h1>
      <p class="page-desc">首充、邀请、签到与投注返水活动</p>
    </header>

    <section v-loading="loading" class="page-section">
      <div
        v-for="section in PROMOTION_SECTIONS"
        :key="section.type"
        class="promotion-section"
      >
        <div class="section-header">
          <div>
            <h2>{{ section.title }}</h2>
            <p class="section-desc">{{ section.desc }}</p>
          </div>
        </div>

        <ActivityCard
          v-if="findActivity(section.type)"
          :activity="findActivity(section.type)"
          :section-desc="section.desc"
          :joining="joiningCode === findActivity(section.type)?.activityCode"
          :claiming="claimingCode === findActivity(section.type)?.activityCode"
          @signup="handleSignup"
          @claim="handleClaim"
        />
        <DevPanel
          v-else
          :title="`${section.title}暂未上线`"
          description="活动列表中暂无该类型活动，请确认 activity_config 已配置。"
        />
      </div>
    </section>

    <section class="page-section">
      <div class="section-header">
        <h2>每日签到</h2>
      </div>
      <div class="checkin-panel">
        <el-button type="primary" :loading="checkingIn" @click="handleCheckIn">今日签到</el-button>
        <span v-if="lastCheckIn" class="checkin-result">
          连续 {{ lastCheckIn.streakDay }} 天 · 奖励 {{ formatMoney(lastCheckIn.rewardAmount) }}
        </span>
      </div>
    </section>

    <section v-loading="historyLoading" class="page-section">
      <div class="section-header">
        <h2>领取记录</h2>
      </div>
      <el-table v-if="rewardRecords.length" :data="rewardRecords" stripe>
        <el-table-column prop="activityName" label="活动" min-width="140" />
        <el-table-column prop="rewardAmount" label="奖励金额" width="120">
          <template #default="{ row }">{{ formatMoney(row.rewardAmount) }}</template>
        </el-table-column>
        <el-table-column prop="statusDesc" label="状态" width="100" />
        <el-table-column prop="rewardedAt" label="时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.rewardedAt) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-else-if="!historyLoading" description="暂无领取记录" />
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as activityApi from '@/api/activity'
import ActivityCard from '@/components/promotions/ActivityCard.vue'
import DevPanel from '@/components/casino/DevPanel.vue'
import { PROMOTION_SECTIONS } from '@/constants/activity'
import { formatDateTime, formatMoney } from '@/utils/format'

const activities = ref([])
const rewardRecords = ref([])
const loading = ref(false)
const historyLoading = ref(false)
const checkingIn = ref(false)
const joiningCode = ref('')
const claimingCode = ref('')
const lastCheckIn = ref(null)

function findActivity(type) {
  return activities.value.find((item) => item.activityType === type)
}

async function loadActivities() {
  loading.value = true
  try {
    const response = await activityApi.listActivities()
    activities.value = response.data.data ?? []
  } catch {
    activities.value = []
  } finally {
    loading.value = false
  }
}

async function loadRewardHistory() {
  historyLoading.value = true
  try {
    const response = await activityApi.rewardHistory({ pageNum: 1, pageSize: 20 })
    rewardRecords.value = response.data.data?.records ?? []
  } catch {
    rewardRecords.value = []
  } finally {
    historyLoading.value = false
  }
}

async function handleSignup(activity) {
  joiningCode.value = activity.activityCode
  try {
    await activityApi.signup({ activityCode: activity.activityCode })
    ElMessage.success('报名成功')
    await loadActivities()
  } finally {
    joiningCode.value = ''
  }
}

async function handleClaim(activity) {
  claimingCode.value = activity.activityCode
  try {
    await activityApi.claimReward({ activityCode: activity.activityCode })
    ElMessage.success('领取成功')
    await loadActivities()
    await loadRewardHistory()
  } finally {
    claimingCode.value = ''
  }
}

async function handleCheckIn() {
  checkingIn.value = true
  try {
    const response = await activityApi.checkIn()
    lastCheckIn.value = response.data.data
    ElMessage.success(lastCheckIn.value?.message || '签到成功')
    await loadRewardHistory()
  } finally {
    checkingIn.value = false
  }
}

onMounted(async () => {
  await loadActivities()
  await loadRewardHistory()
})
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';

.promotion-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.section-desc {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--text-secondary);
}

.checkin-panel {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: var(--border-radius);
  background: var(--bg-elevated);
}

.checkin-result {
  font-size: 13px;
  color: var(--text-secondary);
}
</style>
