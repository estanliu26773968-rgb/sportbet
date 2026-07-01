<template>
  <SystemConfigFormShell
    title="代理佣金配置"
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
            <el-form-item label="一级代理佣金 %">
              <el-input-number v-model="form.l1CommissionPercent" :min="0" :max="100" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="二级代理佣金 %">
              <el-input-number v-model="form.l2CommissionPercent" :min="0" :max="100" :step="0.01" :precision="2" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结算周期">
              <el-radio-group v-model="form.settleCycle">
                <el-radio v-for="item in AGENT_SETTLE_CYCLE_OPTIONS" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最低结算金额">
              <el-input-number v-model="form.minSettleAmount" :min="0" :precision="2" controls-position="right" />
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
import { AGENT_SETTLE_CYCLE_OPTIONS, SYSTEM_CONFIG_KEY } from '@/constants/systemConfig'
import {
  buildAgentCommissionJson,
  createAgentCommissionForm,
  parseAgentCommissionJson,
} from '@/utils/systemConfigMapper'
import SystemConfigFormShell from '@/views/system/components/SystemConfigFormShell.vue'

const { userStore, loading, submitting, detail, form, handleSave, resetForm } = useSystemConfig(
  SYSTEM_CONFIG_KEY.AGENT_COMMISSION,
  {
    createForm: createAgentCommissionForm,
    parseJson: parseAgentCommissionJson,
    buildJson: buildAgentCommissionJson,
  },
)
</script>

<style scoped lang="scss">
.config-form {
  max-width: 760px;
}
</style>
