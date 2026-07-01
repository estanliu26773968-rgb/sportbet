<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">资金审计</h2>
      <p class="page-desc">追踪用户资金流向，校验 wallet_account 与 wallet_ledger 账实一致性</p>
    </div>

    <div class="page-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="用户资金总览" name="overview">
          <OverviewPanel />
        </el-tab-pane>
        <el-tab-pane label="账变流水查询" name="ledger">
          <LedgerQueryPanel />
        </el-tab-pane>
        <el-tab-pane label="资金链路追踪" name="trace">
          <ChainTracePanel />
        </el-tab-pane>
        <el-tab-pane label="对账中心" name="reconcile">
          <ReconcilePanel />
        </el-tab-pane>
        <el-tab-pane label="导出" name="export">
          <ExportPanel />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import OverviewPanel from '@/views/fund-audit/components/OverviewPanel.vue'
import LedgerQueryPanel from '@/views/fund-audit/components/LedgerQueryPanel.vue'
import ChainTracePanel from '@/views/fund-audit/components/ChainTracePanel.vue'
import ReconcilePanel from '@/views/fund-audit/components/ReconcilePanel.vue'
import ExportPanel from '@/views/fund-audit/components/ExportPanel.vue'

const route = useRoute()
const activeTab = ref('overview')

watch(
  () => route.query.tab,
  (tab) => {
    if (tab && ['overview', 'ledger', 'trace', 'reconcile', 'export'].includes(String(tab))) {
      activeTab.value = String(tab)
    }
  },
  { immediate: true },
)
</script>

<style scoped lang="scss">
.page-desc {
  margin-top: 4px;
  color: var(--text-secondary);
  font-size: 13px;
}

:deep(.el-tabs__content) {
  padding-top: 8px;
}
</style>
