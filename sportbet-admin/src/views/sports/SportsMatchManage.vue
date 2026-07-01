<template>

  <div>

    <div class="page-header">

      <h2 class="page-title">体育赛事管理</h2>

    </div>

    <div class="page-card">

      <el-tabs v-model="activeTab">

        <el-tab-pane label="赛事列表" name="match">

          <MatchListPanel />

        </el-tab-pane>

        <el-tab-pane label="盘口管理" name="market">

          <MarketPanel />

        </el-tab-pane>

        <el-tab-pane label="赔率管理" name="odds-manage">

          <OddsManagePanel />

        </el-tab-pane>

        <el-tab-pane label="赛事状态" name="status">

          <MatchStatusPanel />

        </el-tab-pane>

        <el-tab-pane label="赔率推送" name="push">

          <OddsPushPanel />

        </el-tab-pane>

      </el-tabs>

    </div>

  </div>

</template>



<script setup>

import { ref } from 'vue'

import MatchListPanel from './components/MatchListPanel.vue'

import MarketPanel from './components/MarketPanel.vue'

import OddsManagePanel from './components/OddsManagePanel.vue'

import MatchStatusPanel from './components/MatchStatusPanel.vue'

import OddsPushPanel from './components/OddsPushPanel.vue'



const activeTab = ref('match')

</script>



<style scoped lang="scss">

:deep(.el-tabs__content) {

  padding-top: 8px;

}

</style>

