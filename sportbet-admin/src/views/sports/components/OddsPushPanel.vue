<template>
  <div>
    <div class="toolbar">
      <el-button :loading="loading" @click="fetchStatus">刷新</el-button>
      <span v-if="lastRefresh" class="refresh-hint">上次刷新：{{ formatDateTime(lastRefresh) }}</span>
    </div>

    <div v-if="status" class="summary-cards">
      <div class="summary-card">
        <span class="label">WebSocket 连接数</span>
        <span class="value">{{ status.activeConnections }}</span>
      </div>
      <div class="summary-card">
        <span class="label">模拟器</span>
        <span class="value">
          <el-tag :type="status.simulatorEnabled ? 'success' : 'info'" size="small">
            {{ status.simulatorEnabled ? '已启用' : '未启用' }}
          </el-tag>
        </span>
      </div>
      <div class="summary-card">
        <span class="label">自动调度</span>
        <span class="value">
          <el-tag
            v-if="status.schedulerStatus"
            :type="status.schedulerStatus.autoSchedulerRunning ? 'success' : 'warning'"
            size="small"
          >
            {{ status.schedulerStatus.autoSchedulerRunning ? '运行中' : '已停止' }}
          </el-tag>
          <span v-else>—</span>
        </span>
      </div>
    </div>

    <template v-if="status?.schedulerStatus">
      <h4 class="sub-title">调度器配置</h4>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="自动调度开关">
          {{ status.schedulerStatus.enableAutoScheduler ? '开启' : '关闭' }}
        </el-descriptions-item>
        <el-descriptions-item label="Tick 间隔">
          {{ status.schedulerStatus.tickIntervalSeconds }} 秒
        </el-descriptions-item>
        <el-descriptions-item label="比赛时长">
          {{ status.schedulerStatus.matchDurationMinutes }} 分钟
        </el-descriptions-item>
      </el-descriptions>

      <h4 class="sub-title">赛事调度轨迹</h4>
      <el-table
        v-loading="loading"
        :data="status.schedulerStatus.tracks || []"
        stripe
        border
        empty-text="暂无调度轨迹"
      >
        <el-table-column prop="matchId" label="赛事ID" width="90" />
        <el-table-column prop="schedulerPhase" label="调度阶段" width="120" />
        <el-table-column prop="dbMatchStatusDesc" label="DB 状态" width="100" />
        <el-table-column prop="liveStartedAt" label="开赛时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.liveStartedAt) }}</template>
        </el-table-column>
        <el-table-column prop="lastLiveTickAt" label="最近 Tick" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.lastLiveTickAt) }}</template>
        </el-table-column>
        <el-table-column prop="finishedAt" label="结束时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.finishedAt) }}</template>
        </el-table-column>
        <el-table-column prop="settledAt" label="结算时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.settledAt) }}</template>
        </el-table-column>
      </el-table>
    </template>

    <el-empty
      v-else-if="status && !loading"
      description="模拟器未启用，无调度器状态"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import * as sportsbookApi from '@/api/sportsbook'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const status = ref(null)
const lastRefresh = ref(null)

async function fetchStatus() {
  loading.value = true
  try {
    const res = await sportsbookApi.getOddsPushStatus()
    status.value = res.data.data
    lastRefresh.value = new Date().toISOString()
  } finally {
    loading.value = false
  }
}

onMounted(fetchStatus)
</script>

<style scoped lang="scss">
.toolbar {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}
.refresh-hint {
  color: var(--text-secondary);
  font-size: 13px;
}
.summary-cards {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 24px;
}
.summary-card {
  flex: 1;
  min-width: 160px;
  padding: 16px 20px;
  background: var(--card-bg, rgba(255, 255, 255, 0.04));
  border-radius: 8px;
  border: 1px solid var(--border-color, rgba(255, 255, 255, 0.08));
  .label {
    display: block;
    color: var(--text-secondary);
    font-size: 13px;
    margin-bottom: 8px;
  }
  .value {
    font-size: 22px;
    font-weight: 600;
  }
}
.sub-title {
  margin: 20px 0 12px;
  font-size: 14px;
  font-weight: 600;
}
</style>
