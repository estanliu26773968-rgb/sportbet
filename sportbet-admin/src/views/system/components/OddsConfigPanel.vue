<template>
  <SystemConfigFormShell
    title="赔率配置"
    :loading="loading"
    :submitting="submitting"
    :detail="detail"
    :user-store="userStore"
    :handle-save="handleSave"
    :reset-form="resetForm"
  >
    <template #default="{ readonly, submitting: saving, save, reset }">
      <el-form :model="form" label-width="140px" class="config-form" :disabled="readonly" @submit.prevent>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="足球赔率倍率">
              <el-input-number v-model="form.footballRate" :min="0" :max="10" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="篮球赔率倍率">
              <el-input-number v-model="form.basketballRate" :min="0" :max="10" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="滚球赔率倍率">
              <el-input-number v-model="form.liveRate" :min="0" :max="10" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最大赔率">
              <el-input-number v-model="form.maxOdds" :min="1" :max="10000" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最小赔率">
              <el-input-number v-model="form.minOdds" :min="1" :max="100" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="赔率更新时间（秒）">
              <el-input-number v-model="form.refreshSeconds" :min="1" :max="3600" controls-position="right" />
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
import { buildOddsJson, createOddsForm, parseOddsJson } from '@/utils/systemConfigMapper'
import SystemConfigFormShell from '@/views/system/components/SystemConfigFormShell.vue'

const { userStore, loading, submitting, detail, form, handleSave, resetForm } = useSystemConfig(
  SYSTEM_CONFIG_KEY.ODDS,
  {
    createForm: createOddsForm,
    parseJson: parseOddsJson,
    buildJson: buildOddsJson,
  },
)
</script>

<style scoped lang="scss">
.config-form {
  max-width: 760px;
}
</style>
