<template>
  <div v-loading="loading" class="agent-overview">
    <div class="overview-grid">
      <div class="stat-card stat-card--primary">
        <span class="stat-label">累计佣金</span>
        <span class="stat-value">{{ formatMoney(agentInfo?.totalCommission) }}</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">今日佣金</span>
        <span class="stat-value">{{ formatMoney(report?.todayCommissionAmount) }}</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">团队人数</span>
        <span class="stat-value">{{ agentInfo?.teamCount ?? '—' }}</span>
      </div>
      <div class="stat-card">
        <span class="stat-label">佣金比例</span>
        <span class="stat-value">
          {{ agentInfo?.commissionRate != null ? `${Number(agentInfo.commissionRate)}%` : '—' }}
        </span>
      </div>
    </div>

    <div v-if="agentInfo" class="agent-meta">
      <span>代理等级 {{ agentInfo.agentLevelDesc || agentInfo.agentLevel || '—' }}</span>
      <span class="meta-divider">·</span>
      <span>邀请码 {{ agentInfo.inviteCode || '—' }}</span>
      <span class="meta-divider">·</span>
      <span>累计投注 {{ formatMoney(agentInfo.totalBetAmount) }}</span>
    </div>

    <el-alert
      v-if="accessDenied"
      type="warning"
      :closable="false"
      show-icon
      title="当前账号暂无代理权限，请联系平台开通代理资格后查看收益数据。"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import * as agentApi from '@/api/agent'
import { isAgentAccessDenied } from '@/utils/agentError'
import { formatMoney } from '@/utils/format'

const loading = ref(false)
const accessDenied = ref(false)
const agentInfo = ref(null)
const report = ref(null)

async function loadOverview() {
  loading.value = true
  accessDenied.value = false
  try {
    const [infoRes, reportRes] = await Promise.all([
      agentApi.getAgentInfo(),
      agentApi.getAgentReport(),
    ])
    agentInfo.value = infoRes.data.data
    report.value = reportRes.data.data
  } catch (error) {
    agentInfo.value = null
    report.value = null
    if (isAgentAccessDenied(error)) {
      accessDenied.value = true
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)

defineExpose({ reload: loadOverview })
</script>

<style scoped lang="scss">
.agent-overview {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px;
  background: var(--bg-elevated);
  border-radius: var(--border-radius);

  &--primary {
    border: 1px solid rgba(0, 231, 1, 0.2);

    .stat-value {
      color: var(--color-success);
    }
  }
}

.stat-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.stat-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}

.agent-meta {
  font-size: 13px;
  color: var(--text-secondary);
}

.meta-divider {
  margin: 0 8px;
  opacity: 0.5;
}

@media (max-width: 1024px) {
  .overview-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .overview-grid {
    grid-template-columns: 1fr;
  }
}
</style>
