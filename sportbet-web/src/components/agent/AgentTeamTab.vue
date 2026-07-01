<template>
  <div class="team-tab">
    <el-table v-loading="loading" :data="records" stripe empty-text="暂无下级成员">
      <el-table-column prop="username" label="用户名" min-width="120" show-overflow-tooltip />
      <el-table-column prop="level" label="代理层级" width="100" align="center">
        <template #default="{ row }">
          {{ row.levelDesc || row.level || '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="bindAt" label="绑定时间" min-width="160">
        <template #default="{ row }">{{ formatTime(row.bindAt) }}</template>
      </el-table-column>
      <el-table-column prop="userId" label="用户 ID" width="100" align="center" />
      <el-table-column prop="agentPath" label="代理路径" min-width="140" show-overflow-tooltip />
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import * as agentApi from '@/api/agent'

const records = ref([])
const loading = ref(false)

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

async function loadTeam() {
  loading.value = true
  try {
    const response = await agentApi.getDownline()
    records.value = response.data.data ?? []
  } catch {
    records.value = []
  } finally {
    loading.value = false
  }
}

onMounted(loadTeam)

defineExpose({ reload: loadTeam })
</script>

<style scoped lang="scss">
.team-tab {
  min-height: 200px;
}
</style>
