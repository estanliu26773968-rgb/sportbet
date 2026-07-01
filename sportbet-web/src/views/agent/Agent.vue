<template>
  <div class="agent-page">
    <header class="page-header">
      <h1 class="page-title">代理收益中心</h1>
      <p class="page-desc">
        查看团队下级、佣金记录与推广收益
        <template v-if="userStore.username"> · {{ userStore.username }}</template>
      </p>
    </header>

    <section class="overview-card">
      <AgentOverview ref="overviewRef" />
    </section>

    <div class="agent-card">
      <el-tabs v-model="activeTab" class="agent-tabs">
        <el-tab-pane label="Team 团队" name="team">
          <AgentTeamTab ref="teamRef" />
        </el-tab-pane>
        <el-tab-pane label="Commission 佣金" name="commission" lazy>
          <AgentCommissionTab ref="commissionRef" />
        </el-tab-pane>
        <el-tab-pane label="Withdraw 提现" name="withdraw">
          <AgentWithdrawTab />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AgentCommissionTab from '@/components/agent/AgentCommissionTab.vue'
import AgentOverview from '@/components/agent/AgentOverview.vue'
import AgentTeamTab from '@/components/agent/AgentTeamTab.vue'
import AgentWithdrawTab from '@/components/agent/AgentWithdrawTab.vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()

const activeTab = ref('team')
const overviewRef = ref()
const teamRef = ref()
const commissionRef = ref()

watch(
  () => route.query.tab,
  (tab) => {
    if (tab === 'team' || tab === 'commission' || tab === 'withdraw') {
      activeTab.value = tab
    }
  },
  { immediate: true },
)
</script>

<style scoped lang="scss">
.agent-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  padding: 4px 0;
}

.page-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.overview-card,
.agent-card {
  padding: 16px 20px 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.agent-tabs {
  :deep(.el-tabs__header) {
    margin-bottom: 16px;
  }

  :deep(.el-tabs__item) {
    color: var(--text-secondary);
  }

  :deep(.el-tabs__item.is-active) {
    color: var(--color-success);
  }

  :deep(.el-tabs__active-bar) {
    background-color: var(--color-success);
  }
}
</style>
