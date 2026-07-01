<template>
  <div>
    <el-alert
      v-if="!userStore.canWrite"
      type="info"
      :closable="false"
      show-icon
      title="当前角色仅可查看，修改赛事状态需 ADMIN 或 OPERATOR 权限。"
      class="info-alert"
    />

    <el-form :model="form" inline class="search-form" @submit.prevent="loadMatch">
      <el-form-item label="赛事ID" required>
        <el-input
          v-model="form.matchId"
          placeholder="请输入赛事ID"
          clearable
          style="width: 160px"
          @keyup.enter="loadMatch"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="loadMatch">加载赛事</el-button>
      </el-form-item>
    </el-form>

    <template v-if="match">
      <el-descriptions :column="2" border class="match-info">
        <el-descriptions-item label="联赛">{{ match.leagueName }}</el-descriptions-item>
        <el-descriptions-item label="对阵">{{ match.homeTeam }} vs {{ match.awayTeam }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">
          <el-tag :type="getMatchStatusTagType(match.matchStatusDesc)" size="small">
            {{ getMatchStatusLabel(match.matchStatusDesc) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="投注状态">{{ match.betStatusDesc }}</el-descriptions-item>
        <el-descriptions-item label="当前比分">
          {{ match.homeScore ?? 0 }} : {{ match.awayScore ?? 0 }}
        </el-descriptions-item>
        <el-descriptions-item label="开赛时间">{{ formatDateTime(match.startTime) }}</el-descriptions-item>
      </el-descriptions>

      <el-form
        :model="updateForm"
        label-width="100px"
        class="update-form"
        @submit.prevent
      >
        <el-form-item label="赛事状态" required>
          <el-select v-model="updateForm.matchStatus" style="width: 200px">
            <el-option
              v-for="item in MATCH_STATUS_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="投注状态">
          <el-select v-model="updateForm.betStatus" style="width: 200px">
            <el-option
              v-for="item in BET_STATUS_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="主队得分">
          <el-input-number v-model="updateForm.homeScore" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="客队得分">
          <el-input-number v-model="updateForm.awayScore" :min="0" :max="999" />
        </el-form-item>
        <el-form-item>
          <el-button
            type="primary"
            :loading="submitting"
            :disabled="!userStore.canWrite"
            @click="handleSubmit"
          >
            更新状态
          </el-button>
        </el-form-item>
      </el-form>
    </template>

    <el-empty v-else-if="searched && !loading" description="未找到赛事，请检查赛事ID" />
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as sportsbookApi from '@/api/sportsbook'
import {
  BET_STATUS_OPTIONS,
  MATCH_STATUS_OPTIONS,
  getMatchStatusLabel,
  getMatchStatusTagType,
} from '@/constants/sportsMatch'
import { useUserStore } from '@/stores/user'
import { formatDateTime } from '@/utils/format'

const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const searched = ref(false)
const match = ref(null)

const form = reactive({ matchId: '' })
const updateForm = reactive({
  matchStatus: 'NOT_STARTED',
  betStatus: 0,
  homeScore: 0,
  awayScore: 0,
})

async function loadMatch() {
  if (!form.matchId) {
    ElMessage.warning('请输入赛事ID')
    return
  }
  loading.value = true
  searched.value = true
  match.value = null
  try {
    const res = await sportsbookApi.getAdminMatchDetail(form.matchId)
    match.value = res.data.data
    if (match.value) {
      updateForm.matchStatus = match.value.matchStatusDesc
      updateForm.betStatus = match.value.betStatus ?? 0
      updateForm.homeScore = match.value.homeScore ?? 0
      updateForm.awayScore = match.value.awayScore ?? 0
    }
  } catch {
    match.value = null
  } finally {
    loading.value = false
  }
}

async function handleSubmit() {
  if (!match.value) return
  try {
    await ElMessageBox.confirm('确认更新赛事状态？变更将通过 WebSocket 推送给前端。', '确认', {
      type: 'warning',
    })
  } catch {
    return
  }
  submitting.value = true
  try {
    const res = await sportsbookApi.updateAdminMatchStatus({
      matchId: match.value.matchId,
      matchStatus: updateForm.matchStatus,
      betStatus: updateForm.betStatus,
      homeScore: updateForm.homeScore,
      awayScore: updateForm.awayScore,
    })
    ElMessage.success(res.data.data?.message || '赛事状态已更新')
    await loadMatch()
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped lang="scss">
.match-info {
  margin-bottom: 24px;
}
.update-form {
  max-width: 480px;
}
</style>
