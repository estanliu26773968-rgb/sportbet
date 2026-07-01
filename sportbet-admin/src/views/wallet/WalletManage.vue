<template>

  <div>

    <div class="page-header">

      <h2 class="page-title">钱包管理</h2>

    </div>



    <div class="page-card">

      <el-tabs v-model="activeTab">

        <el-tab-pane label="余额查询" name="balance">

          <BalancePanel />

        </el-tab-pane>

        <el-tab-pane label="账变流水" name="ledger">

          <LedgerPanel />

        </el-tab-pane>

        <el-tab-pane label="人工调账" name="adjust">

          <AdjustPanel />

        </el-tab-pane>

        <el-tab-pane label="冻结记录" name="freeze">

          <FreezeRecordPanel />

        </el-tab-pane>

        <el-tab-pane label="解冻记录" name="unfreeze">

          <UnfreezeRecordPanel />

        </el-tab-pane>

        <el-tab-pane label="资金审计" name="audit">

          <AuditPanel />

        </el-tab-pane>

      </el-tabs>

    </div>

  </div>

</template>



<script setup>

import { ref } from 'vue'

import BalancePanel from '@/views/wallet/components/BalancePanel.vue'

import LedgerPanel from '@/views/wallet/components/LedgerPanel.vue'

import AdjustPanel from '@/views/wallet/components/AdjustPanel.vue'

import FreezeRecordPanel from '@/views/wallet/components/FreezeRecordPanel.vue'

import UnfreezeRecordPanel from '@/views/wallet/components/UnfreezeRecordPanel.vue'

import AuditPanel from '@/views/wallet/components/AuditPanel.vue'



const activeTab = ref('balance')

</script>



<style scoped lang="scss">

:deep(.el-tabs__content) {

  padding-top: 8px;

}

</style>

