<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">彩票管理</h2>
    </div>
    <div class="page-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="彩票订单" name="order">
          <ResettleOrderPanel
            :fetch-fn="listLotteryOrders"
            :resettle-fn="resettleLottery"
          />
        </el-tab-pane>
        <el-tab-pane label="追号记录" name="chase">
          <ResettleOrderPanel
            :fetch-fn="listLotteryChase"
            :show-resettle="false"
            :show-win-amount="false"
          />
        </el-tab-pane>
        <el-tab-pane label="彩种管理" name="lottery-type">
          <DevTabPlaceholder title="彩种管理" hint="双色球/大乐透/时时彩 彩种开关与限额配置接口尚未开放。" />
        </el-tab-pane>
        <el-tab-pane label="开奖管理" name="draw">
          <DevTabPlaceholder title="开奖管理" hint="lottery_issue / lottery_result Admin 接口尚未开放。" />
        </el-tab-pane>
        <el-tab-pane label="派奖管理" name="reward">
          <DevTabPlaceholder title="派奖管理" hint="lottery_settlement Admin 查询接口尚未开放。" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { listLotteryChase, listLotteryOrders, resettleLottery } from '@/api/lottery'
import DevTabPlaceholder from '@/views/wallet/components/DevTabPlaceholder.vue'
import ResettleOrderPanel from '@/views/shared/ResettleOrderPanel.vue'

const activeTab = ref('order')
</script>

<style scoped lang="scss">
:deep(.el-tabs__content) {
  padding-top: 8px;
}
</style>
