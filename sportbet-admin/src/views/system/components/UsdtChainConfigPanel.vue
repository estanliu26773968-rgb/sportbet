<template>
  <SystemConfigFormShell
    title="USDT 链配置"
    :loading="loading"
    :submitting="submitting"
    :detail="detail"
    :user-store="userStore"
    :handle-save="handleSave"
    :reset-form="resetForm"
  >
    <template #default="{ readonly, submitting: saving, save, reset }">
      <el-form :model="form" label-width="130px" class="config-form" :disabled="readonly" @submit.prevent>
        <div v-for="chain in CHAIN_SECTIONS" :key="chain.key" class="chain-section">
          <h4 class="section-title">{{ chain.label }}</h4>
          <el-row :gutter="24">
            <el-col :span="8">
              <el-form-item label="充值开关">
                <el-switch v-model="form[chain.key].depositEnabled" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="提款开关">
                <el-switch v-model="form[chain.key].withdrawEnabled" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="确认数">
                <el-input-number v-model="form[chain.key].confirmations" :min="1" :max="999" controls-position="right" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="最小充值金额">
                <el-input-number v-model="form[chain.key].minDeposit" :min="0" :precision="2" controls-position="right" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="最小提款金额">
                <el-input-number v-model="form[chain.key].minWithdraw" :min="0" :precision="2" controls-position="right" />
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="手续费">
                <el-input-number v-model="form[chain.key].fee" :min="0" :precision="4" controls-position="right" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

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
import {
  buildUsdtChainJson,
  createUsdtChainForm,
  parseUsdtChainJson,
} from '@/utils/systemConfigMapper'
import SystemConfigFormShell from '@/views/system/components/SystemConfigFormShell.vue'

const CHAIN_SECTIONS = [
  { key: 'trc20', label: 'TRC20' },
  { key: 'erc20', label: 'ERC20' },
  { key: 'bep20', label: 'BEP20' },
]

const { userStore, loading, submitting, detail, form, handleSave, resetForm } = useSystemConfig(
  SYSTEM_CONFIG_KEY.USDT_CHAIN,
  {
    createForm: createUsdtChainForm,
    parseJson: parseUsdtChainJson,
    buildJson: buildUsdtChainJson,
  },
)
</script>

<style scoped lang="scss">
.config-form {
  max-width: 960px;
}
.chain-section {
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.section-title {
  margin: 0 0 16px;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}
</style>
