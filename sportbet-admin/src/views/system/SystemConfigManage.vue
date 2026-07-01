<template>



  <div>



    <div class="page-header">



      <h2 class="page-title">系统配置</h2>



    </div>



    <div class="page-card">



      <el-tabs v-model="activeTab">



        <el-tab-pane label="支付渠道" name="payment">



          <PaymentChannelPanel />



        </el-tab-pane>



        <el-tab-pane label="USDT链配置" name="usdt">



          <UsdtChainConfigPanel />



        </el-tab-pane>



        <el-tab-pane label="赔率配置" name="odds">



          <OddsConfigPanel />



        </el-tab-pane>



        <el-tab-pane label="限额配置" name="limit">



          <LimitConfigPanel />



        </el-tab-pane>



        <el-tab-pane label="返水比例" name="rebate">



          <RebateConfigPanel />



        </el-tab-pane>



        <el-tab-pane label="代理佣金" name="commission">



          <AgentCommissionConfigPanel />



        </el-tab-pane>



      </el-tabs>



    </div>



  </div>



</template>







<script setup>



import { ref } from 'vue'



import AgentCommissionConfigPanel from '@/views/system/components/AgentCommissionConfigPanel.vue'



import LimitConfigPanel from '@/views/system/components/LimitConfigPanel.vue'



import OddsConfigPanel from '@/views/system/components/OddsConfigPanel.vue'



import PaymentChannelPanel from '@/views/system/components/PaymentChannelPanel.vue'



import RebateConfigPanel from '@/views/system/components/RebateConfigPanel.vue'



import UsdtChainConfigPanel from '@/views/system/components/UsdtChainConfigPanel.vue'







const activeTab = ref('payment')



</script>







<style scoped lang="scss">



:deep(.el-tabs__content) {



  padding-top: 8px;



}



</style>


