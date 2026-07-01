<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">老虎机管理</h2>
    </div>
    <div class="page-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="Spin记录" name="spin">
          <ResettleOrderPanel
            :fetch-fn="listSlotOrders"
            :resettle-fn="resettleSlot"
          />
        </el-tab-pane>
        <el-tab-pane label="厂商管理" name="provider">
          <DevTabPlaceholder title="厂商管理" hint="slot_provider Admin 接口尚未开放。支持 PG / Pragmatic / JDB / CQ9。" />
        </el-tab-pane>
        <el-tab-pane label="游戏管理" name="game">
          <DevTabPlaceholder title="游戏管理" hint="slot_game Admin 接口尚未开放。" />
        </el-tab-pane>
        <el-tab-pane label="派奖记录" name="reward">
          <DevTabPlaceholder title="派奖记录" />
        </el-tab-pane>
        <el-tab-pane label="奖池管理" name="jackpot">
          <DevTabPlaceholder title="奖池管理" hint="jackpot_record Admin 接口尚未开放。" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { listSlotOrders, resettleSlot } from '@/api/slot'
import DevTabPlaceholder from '@/views/wallet/components/DevTabPlaceholder.vue'
import ResettleOrderPanel from '@/views/shared/ResettleOrderPanel.vue'

const activeTab = ref('spin')
</script>

<style scoped lang="scss">
:deep(.el-tabs__content) {
  padding-top: 8px;
}
</style>
