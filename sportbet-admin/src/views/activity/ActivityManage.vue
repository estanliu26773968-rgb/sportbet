<template>

  <div>

    <div class="page-header">

      <h2 class="page-title">活动管理</h2>

    </div>

    <div class="page-card">

      <el-tabs v-model="activeTab">

        <el-tab-pane label="活动列表" name="list">

          <ActivityListPanel />

        </el-tab-pane>

        <el-tab-pane label="奖励发放记录" name="reward">

          <ActivityRewardPanel />

        </el-tab-pane>

        <el-tab-pane label="首充活动" name="first">

          <ActivityTypePanel :activity-type="ACTIVITY_TYPE.FIRST_DEPOSIT" />

        </el-tab-pane>

        <el-tab-pane label="邀请活动" name="invite">

          <ActivityTypePanel :activity-type="ACTIVITY_TYPE.INVITE_REWARD" />

        </el-tab-pane>

        <el-tab-pane label="签到活动" name="checkin">

          <CheckInActivityPanel />

        </el-tab-pane>

        <el-tab-pane label="返水活动" name="rebate">

          <ActivityTypePanel :activity-type="ACTIVITY_TYPE.TURNOVER_BONUS" />

        </el-tab-pane>

      </el-tabs>

    </div>

  </div>

</template>



<script setup>

import { ref } from 'vue'

import ActivityListPanel from '@/views/activity/components/ActivityListPanel.vue'

import ActivityRewardPanel from '@/views/activity/components/ActivityRewardPanel.vue'

import ActivityTypePanel from '@/views/activity/components/ActivityTypePanel.vue'

import CheckInActivityPanel from '@/views/activity/components/CheckInActivityPanel.vue'

import { ACTIVITY_TYPE } from '@/constants/activity'



const activeTab = ref('list')

</script>



<style scoped lang="scss">

:deep(.el-tabs__content) {

  padding-top: 8px;

}

</style>

