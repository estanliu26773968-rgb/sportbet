<template>

  <div>

    <div class="page-header">

      <h2 class="page-title">提款管理</h2>

    </div>

    <div class="page-card">

      <el-tabs v-model="activeTab">

        <el-tab-pane label="USDT提款" name="crypto">

          <CryptoWithdrawPanel />

        </el-tab-pane>

        <el-tab-pane label="审核操作" name="audit">

          <WithdrawAuditPanel />

        </el-tab-pane>

        <el-tab-pane label="法币提款" name="fiat">

          <FiatWithdrawPanel />

        </el-tab-pane>

      </el-tabs>

    </div>

  </div>

</template>



<script setup>

import { ref } from 'vue'

import CryptoWithdrawPanel from '@/views/withdraw/components/CryptoWithdrawPanel.vue'

import FiatWithdrawPanel from '@/views/withdraw/components/FiatWithdrawPanel.vue'

import WithdrawAuditPanel from '@/views/withdraw/components/WithdrawAuditPanel.vue'



const activeTab = ref('crypto')

</script>



<style scoped lang="scss">

:deep(.el-tabs__content) {

  padding-top: 8px;

}

</style>

