<template>

  <div>

    <div class="page-header">

      <h2 class="page-title">充值管理</h2>

    </div>

    <div class="page-card">

      <el-tabs v-model="activeTab">

        <el-tab-pane label="法币充值" name="fiat">

          <FiatRechargePanel />

        </el-tab-pane>

        <el-tab-pane label="USDT充值" name="crypto">

          <CryptoRechargePanel />

        </el-tab-pane>

        <el-tab-pane label="渠道统计" name="channel">

          <ChannelStatsPanel />

        </el-tab-pane>

        <el-tab-pane label="充值报表" name="report">

          <RechargeReportPanel />

        </el-tab-pane>

      </el-tabs>

    </div>

  </div>

</template>



<script setup>

import { ref } from 'vue'

import ChannelStatsPanel from '@/views/recharge/components/ChannelStatsPanel.vue'

import CryptoRechargePanel from '@/views/recharge/components/CryptoRechargePanel.vue'

import FiatRechargePanel from '@/views/recharge/components/FiatRechargePanel.vue'

import RechargeReportPanel from '@/views/recharge/components/RechargeReportPanel.vue'



const activeTab = ref('fiat')

</script>



<style scoped lang="scss">

:deep(.el-tabs__content) {

  padding-top: 8px;

}

</style>

