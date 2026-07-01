<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">真人娱乐场管理</h2>
    </div>
    <div class="page-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="游戏记录" name="order">
          <ResettleOrderPanel
            :fetch-fn="listCasinoOrders"
            :resettle-fn="resettleCasino"
          />
        </el-tab-pane>
        <el-tab-pane label="百家乐" name="baccarat">
          <p class="tab-hint">百家乐独立模块已上线，请前往 <router-link to="/casino/baccarat">百家乐管理</router-link>。</p>
        </el-tab-pane>
        <el-tab-pane label="桌台管理" name="table">
          <DevTabPlaceholder title="桌台管理" hint="通用 casino_table Admin 接口尚未开放，百家乐请使用百家乐管理。" />
        </el-tab-pane>
        <el-tab-pane label="游戏厂商" name="provider">
          <DevTabPlaceholder title="游戏厂商管理" hint="casino_provider Admin 接口尚未开放。" />
        </el-tab-pane>
        <el-tab-pane label="Session管理" name="session">
          <DevTabPlaceholder title="Session管理" hint="casino_game_session Admin 接口尚未开放。" />
        </el-tab-pane>
        <el-tab-pane label="结算记录" name="settlement">
          <DevTabPlaceholder title="结算记录" hint="casino_settlement Admin 查询接口尚未开放。" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { listCasinoOrders, resettleCasino } from '@/api/casino'
import DevTabPlaceholder from '@/views/wallet/components/DevTabPlaceholder.vue'
import ResettleOrderPanel from '@/views/shared/ResettleOrderPanel.vue'

const activeTab = ref('order')
</script>

<style scoped lang="scss">
:deep(.el-tabs__content) {
  padding-top: 8px;
}
</style>
