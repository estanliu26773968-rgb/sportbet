<template>
  <SystemConfigFormShell
    title="投注限额配置"
    :loading="loading"
    :submitting="submitting"
    :detail="detail"
    :user-store="userStore"
    :handle-save="handleSave"
    :reset-form="resetForm"
  >
    <template #default="{ readonly, submitting: saving, save, reset }">
      <el-form :model="form" label-width="180px" class="config-form" :disabled="readonly" @submit.prevent>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="体育单注最低金额">
              <el-input-number v-model="form.sportMinBet" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="体育单注最高金额">
              <el-input-number v-model="form.sportMaxBet" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="滚球最低金额">
              <el-input-number v-model="form.liveMinBet" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="滚球最高金额">
              <el-input-number v-model="form.liveMaxBet" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单用户单场最大投注额">
              <el-input-number v-model="form.userMatchMaxBet" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单用户每日最大投注额">
              <el-input-number v-model="form.userDailyMaxBet" :min="0" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item v-if="!readonly">
          <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </template>
  </SystemConfigFormShell>
</template>

<script setup>
import { useSystemConfig } from '@/composables/useSystemConfig'
import { SYSTEM_CONFIG_KEY } from '@/constants/systemConfig'
import { buildLimitJson, createLimitForm, parseLimitJson } from '@/utils/systemConfigMapper'
import SystemConfigFormShell from '@/views/system/components/SystemConfigFormShell.vue'

const { userStore, loading, submitting, detail, form, handleSave, resetForm } = useSystemConfig(
  SYSTEM_CONFIG_KEY.LIMIT,
  {
    createForm: createLimitForm,
    parseJson: parseLimitJson,
    buildJson: buildLimitJson,
  },
)
</script>

<style scoped lang="scss">
.config-form {
  max-width: 820px;
}
</style>
