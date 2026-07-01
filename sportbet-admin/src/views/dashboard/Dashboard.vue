<template>
  <div v-loading="loading">
    <div class="page-header">
      <h2 class="page-title">仪表盘</h2>
      <span v-if="data?.statDate" class="stat-date">统计日期：{{ data.statDate }}</span>
    </div>

    <div class="stat-grid">
      <div v-for="card in primaryCards" :key="card.key" class="stat-card page-card">
        <div class="stat-label">{{ card.label }}</div>
        <div class="stat-value">{{ card.value }}</div>
        <div v-if="card.sub" class="stat-sub">{{ card.sub }}</div>
      </div>
    </div>

    <div class="stat-grid stat-grid--secondary">
      <div v-for="card in secondaryCards" :key="card.key" class="stat-card page-card stat-card--small">
        <div class="stat-label">{{ card.label }}</div>
        <div class="stat-value stat-value--small">{{ card.value }}</div>
      </div>
    </div>

    <div class="panel-row">
      <div class="page-card panel-block">
        <h3 class="panel-title">最近法币充值</h3>
        <el-table :data="data?.recentFiatRecharges || []" stripe border size="small">
          <el-table-column prop="orderNo" label="订单号" min-width="150" show-overflow-tooltip />
          <el-table-column prop="userId" label="用户ID" width="90" />
          <el-table-column prop="amount" label="金额" min-width="100">
            <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="statusDesc" label="状态" width="90" />
          <el-table-column prop="createdAt" label="时间" min-width="160">
            <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!data?.recentFiatRecharges?.length" description="暂无充值记录" />
      </div>

      <div class="page-card panel-block">
        <h3 class="panel-title">最近 USDT 提款</h3>
        <el-table :data="data?.recentWithdraws || []" stripe border size="small">
          <el-table-column prop="orderNo" label="订单号" min-width="150" show-overflow-tooltip />
          <el-table-column prop="userId" label="用户ID" width="90" />
          <el-table-column prop="amount" label="金额" min-width="110">
            <template #default="{ row }">{{ formatMoney(row.amount, 'USDT') }}</template>
          </el-table-column>
          <el-table-column prop="statusDesc" label="状态" width="90" />
          <el-table-column prop="createdAt" label="时间" min-width="160">
            <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!data?.recentWithdraws?.length" description="暂无提款记录" />
      </div>
    </div>

    <div class="quick-links page-card">
      <h3 class="panel-title">快捷入口</h3>
      <div class="link-row">
        <el-button @click="router.push('/member')">会员管理</el-button>
        <el-button @click="router.push('/recharge')">充值管理</el-button>
        <el-button @click="router.push('/withdraw')">提款管理</el-button>
        <el-button @click="router.push('/sports/bet')">体育投注</el-button>
        <el-button @click="router.push('/wallet')">钱包管理</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as dashboardApi from '@/api/dashboard'
import { formatDateTime, formatMoney } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const data = ref(null)

const primaryCards = computed(() => {
  if (!data.value) return []
  return [
    {
      key: 'users',
      label: '今日新增用户',
      value: data.value.todayNewUsers ?? 0,
      sub: `总用户 ${data.value.totalUsers ?? 0} · 冻结 ${data.value.frozenUserCount ?? 0}`,
    },
    {
      key: 'recharge',
      label: '今日充值',
      value: formatMoney(data.value.todayFiatRechargeAmount),
      sub: `法币 ${data.value.todayFiatRechargeCount ?? 0} 笔 · USDT ${formatMoney(data.value.todayUsdtRechargeAmount, 'USDT')} (${data.value.todayUsdtRechargeCount ?? 0} 笔)`,
    },
    {
      key: 'withdraw',
      label: '今日 USDT 提现',
      value: formatMoney(data.value.todayUsdtWithdrawAmount, 'USDT'),
      sub: `${data.value.todayUsdtWithdrawCount ?? 0} 笔 · 待审核 ${data.value.pendingWithdrawAuditCount ?? 0}`,
    },
    {
      key: 'bet',
      label: '今日投注额',
      value: formatMoney(data.value.todayTotalBetAmount),
      sub: `${data.value.todayTotalBetCount ?? 0} 笔（体育/娱乐场/老虎机/彩票）`,
    },
  ]
})

const secondaryCards = computed(() => {
  if (!data.value) return []
  return [
    { key: 'sports', label: '体育投注', value: `${formatMoney(data.value.todaySportsBetAmount)} / ${data.value.todaySportsBetCount ?? 0} 笔` },
    { key: 'casino', label: '娱乐场投注', value: `${formatMoney(data.value.todayCasinoBetAmount)} / ${data.value.todayCasinoBetCount ?? 0} 笔` },
    { key: 'slot', label: '老虎机投注', value: `${formatMoney(data.value.todaySlotBetAmount)} / ${data.value.todaySlotBetCount ?? 0} 笔` },
    { key: 'lottery', label: '彩票投注', value: `${formatMoney(data.value.todayLotteryBetAmount)} / ${data.value.todayLotteryBetCount ?? 0} 笔` },
  ]
})

async function fetchDashboard() {
  loading.value = true
  try {
    const res = await dashboardApi.getDashboard()
    data.value = res.data.data
  } finally {
    loading.value = false
  }
}

onMounted(fetchDashboard)
</script>

<style scoped lang="scss">
.page-header {
  display: flex;
  align-items: baseline;
  gap: 16px;
}

.stat-date {
  color: var(--text-secondary);
  font-size: 13px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--layout-gap);
  margin-bottom: var(--layout-gap);

  &--secondary {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

.stat-card {
  padding: 20px;

  &--small {
    padding: 16px;
  }
}

.stat-label {
  color: var(--text-secondary);
  font-size: 13px;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-success);
  line-height: 1.2;

  &--small {
    font-size: 16px;
  }
}

.stat-sub {
  margin-top: 10px;
  color: var(--text-secondary);
  font-size: 12px;
  line-height: 1.5;
}

.panel-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--layout-gap);
  margin-bottom: var(--layout-gap);
}

.panel-block {
  padding: 16px;
}

.panel-title {
  margin: 0 0 12px;
  font-size: 15px;
}

.quick-links {
  padding: 16px;
}

.link-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

@media (max-width: 1200px) {
  .stat-grid,
  .stat-grid--secondary,
  .panel-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .stat-grid,
  .stat-grid--secondary,
  .panel-row {
    grid-template-columns: 1fr;
  }
}
</style>
