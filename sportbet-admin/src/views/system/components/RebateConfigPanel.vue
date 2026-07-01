<template>
  <SystemConfigFormShell
    title="返水配置"
    :loading="loading"
    :submitting="submitting"
    :detail="detail"
    :user-store="userStore"
    :handle-save="handleSave"
    :reset-form="resetForm"
  >
    <template #default="{ readonly, submitting: saving, save, reset }">
      <el-form :model="form" label-width="120px" class="config-form" :disabled="readonly" @submit.prevent>
        <el-row :gutter="24">
          <el-col :span="12">
            <el-form-item label="体育返水 %">
              <el-input-number v-model="form.sportRebatePercent" :min="0" :max="100" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="真人返水 %">
              <el-input-number v-model="form.casinoRebatePercent" :min="0" :max="100" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="老虎机返水 %">
              <el-input-number v-model="form.slotRebatePercent" :min="0" :max="100" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="彩票返水 %">
              <el-input-number v-model="form.lotteryRebatePercent" :min="0" :max="100" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否启用返水">
              <el-switch v-model="form.enabled" active-text="启用" inactive-text="停用" />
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
import { buildRebateJson, createRebateForm, parseRebateJson } from '@/utils/systemConfigMapper'
import SystemConfigFormShell from '@/views/system/components/SystemConfigFormShell.vue'

const { userStore, loading, submitting, detail, form, handleSave, resetForm } = useSystemConfig(
  SYSTEM_CONFIG_KEY.REBATE,
  {
    createForm: createRebateForm,
    parseJson: parseRebateJson,
    buildJson: buildRebateJson,
  },
)
</script>

<style scoped lang="scss">
.config-form {
  max-width: 760px;
}
</style>
