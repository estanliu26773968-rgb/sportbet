<template>

  <div>

    <div class="page-header">

      <h2 class="page-title">代理管理</h2>

    </div>

    <div class="page-card">

      <el-tabs v-model="activeTab">

        <el-tab-pane label="代理列表" name="list">

          <AgentListPanel />

        </el-tab-pane>

        <el-tab-pane label="佣金报表" name="report">

          <AgentReportPanel />

        </el-tab-pane>

        <el-tab-pane label="佣金记录" name="commission">

          <AgentCommissionPanel />

        </el-tab-pane>

        <el-tab-pane label="团队结构" name="team">

          <AgentTeamPanel />

        </el-tab-pane>

        <el-tab-pane label="代理提现审核" name="withdraw">

          <AgentWithdrawAuditPanel />

        </el-tab-pane>

      </el-tabs>

    </div>

  </div>

</template>



<script setup>

import { ref } from 'vue'

import AgentCommissionPanel from '@/views/agent/components/AgentCommissionPanel.vue'

import AgentListPanel from '@/views/agent/components/AgentListPanel.vue'

import AgentReportPanel from '@/views/agent/components/AgentReportPanel.vue'

import AgentTeamPanel from '@/views/agent/components/AgentTeamPanel.vue'

import AgentWithdrawAuditPanel from '@/views/agent/components/AgentWithdrawAuditPanel.vue'



const activeTab = ref('list')

</script>



<style scoped lang="scss">

:deep(.el-tabs__content) {

  padding-top: 8px;

}

</style>

