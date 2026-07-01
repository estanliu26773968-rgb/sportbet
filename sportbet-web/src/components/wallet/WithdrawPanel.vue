<template>
  <div class="withdraw-panel">
    <h3 class="panel-title">提款</h3>

    <section class="withdraw-section">
      <h4 class="section-title">法币提款（银行卡）</h4>
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="功能开发中"
        description="OpenAPI 暂未提供法币用户提款申请接口（无 POST /api/withdraw/apply、GET /api/withdraw/list）。POST /api/wallet/withdraw 为账变内部接口，不可用于跳过审核流程。"
      />
      <el-form label-position="top" class="disabled-form">
        <el-form-item label="提款金额">
          <el-input-number
            :model-value="100"
            disabled
            class="full-width"
          />
        </el-form-item>
        <el-form-item label="银行卡">
          <el-input disabled placeholder="待 OpenAPI 支持后绑定" />
        </el-form-item>
        <el-button disabled class="full-width">提交提款（开发中）</el-button>
      </el-form>
    </section>

    <section class="withdraw-section">
      <h4 class="section-title">USDT 提款</h4>
      <p class="section-desc">对接 OpenAPI POST /api/crypto/withdraw，提交后冻结余额并进入审核流程。</p>

      <div class="usdt-balance-hint" :class="{ 'usdt-balance-hint--warn': !hasEnoughBalance }">
        <span>{{ form.chainType }} 可用：{{ formatMoney(chainBalance.availableBalance, 'USDT') }}</span>
        <span>冻结：{{ formatMoney(chainBalance.frozenBalance, 'USDT') }}</span>
        <span>本次需冻结：{{ formatMoney(requiredTotal, 'USDT') }}（含手续费 {{ withdrawFeeHint }}）</span>
      </div>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="handleSubmit"
      >
        <el-form-item label="链类型" prop="chainType">
          <el-select v-model="form.chainType" class="full-width">
            <el-option
              v-for="item in chainOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="USDT 地址" prop="toAddress">
          <el-input
            v-model="form.toAddress"
            placeholder="请输入提现目标地址"
            clearable
          />
        </el-form-item>

        <el-form-item label="提款金额" prop="amount">
          <el-input-number
            v-model="form.amount"
            :min="1"
            :precision="4"
            :step="10"
            class="full-width"
          />
        </el-form-item>

        <el-button
          class="submit-btn full-width"
          type="primary"
          :loading="submitting"
          native-type="submit"
        >
          提交 USDT 提款
        </el-button>
      </el-form>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as withdrawApi from '@/api/withdraw'
import { CHAIN_TYPE_OPTIONS, getWithdrawFee } from '@/utils/withdrawLabels'
import { formatMoney } from '@/utils/format'
import { useWalletStore } from '@/stores/wallet'

const emit = defineEmits(['withdrawn'])

const walletStore = useWalletStore()
const formRef = ref()
const submitting = ref(false)
const chainOptions = CHAIN_TYPE_OPTIONS

const form = reactive({
  chainType: 'TRC20',
  toAddress: '',
  amount: 100,
})

const WITHDRAW_FEE_HINT = {
  TRC20: '1 USDT',
  ERC20: '5 USDT',
  BEP20: '0.5 USDT',
}

const withdrawFeeHint = computed(() => WITHDRAW_FEE_HINT[form.chainType] || '—')
const withdrawFeeAmount = computed(() => getWithdrawFee(form.chainType))
const chainBalance = computed(() => walletStore.usdtChainBalance(form.chainType))
const requiredTotal = computed(() => Number(form.amount || 0) + withdrawFeeAmount.value)
const hasEnoughBalance = computed(() => (
  chainBalance.value.availableBalance >= requiredTotal.value
))

const rules = {
  chainType: [{ required: true, message: '请选择链类型', trigger: 'change' }],
  toAddress: [{ required: true, message: '请输入 USDT 地址', trigger: 'blur' }],
  amount: [{ required: true, message: '请输入提款金额', trigger: 'blur' }],
}

function genIdempotentKey() {
  return `WD_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  if (!hasEnoughBalance.value) {
    ElMessage.warning(
      `${form.chainType} 可用 ${formatMoney(chainBalance.value.availableBalance, 'USDT')}，`
      + `提款 ${form.amount} + 手续费 ${withdrawFeeAmount.value} 需 ${formatMoney(requiredTotal.value, 'USDT')}`,
    )
    return
  }

  submitting.value = true
  try {
    const response = await withdrawApi.applyCryptoWithdraw({
      chainType: form.chainType,
      toAddress: form.toAddress.trim(),
      amount: form.amount,
      idempotentKey: genIdempotentKey(),
    })
    const data = response.data.data
    ElMessage.success('提款申请已提交，请等待审核')
    if (data?.withdrawNo) {
      ElMessage.info(`提款单号：${data.withdrawNo}`)
    }
    await walletStore.fetchAllBalances()
    emit('withdrawn', data)
  } catch (error) {
    if (error?.message?.includes('OpenAPI 暂未提供')) {
      ElMessage.warning(error.message)
    } else if (error?.code === 3001 || error?.message?.includes('余额不足')) {
      ElMessage.warning(
        `${form.chainType} 链余额不足：可用 ${formatMoney(chainBalance.value.availableBalance, 'USDT')}，`
        + `需 ${formatMoney(requiredTotal.value, 'USDT')}（含手续费）`,
      )
    }
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  walletStore.fetchUsdtBalance()
})

defineExpose({
  setChainType(value) {
    if (value && chainOptions.some((item) => item.value === value)) {
      form.chainType = value
    }
  },
})
</script>

<style scoped lang="scss">
.withdraw-panel {
  padding: 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.panel-title {
  margin: 0 0 16px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.withdraw-section {
  padding-bottom: 20px;
  margin-bottom: 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);

  &:last-child {
    margin-bottom: 0;
    padding-bottom: 0;
    border-bottom: none;
  }
}

.section-title {
  margin: 0 0 8px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.section-desc {
  margin: 0 0 12px;
  font-size: 13px;
  color: var(--text-secondary);
}

.usdt-balance-hint {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  padding: 10px 12px;
  margin-bottom: 12px;
  font-size: 13px;
  color: var(--text-primary);
  background: rgba(64, 158, 255, 0.08);
  border: 1px solid rgba(64, 158, 255, 0.2);
  border-radius: var(--border-radius);

  &--warn {
    background: rgba(230, 162, 60, 0.1);
    border-color: rgba(230, 162, 60, 0.35);
  }
}

.fee-hint {
  color: var(--text-secondary);
}

.disabled-form {
  margin-top: 12px;
  opacity: 0.72;
}

.full-width {
  width: 100%;
}

.submit-btn {
  --el-button-bg-color: var(--color-success);
  --el-button-border-color: var(--color-success);
  --el-button-hover-bg-color: #1fff20;
  --el-button-hover-border-color: #1fff20;
}

:deep(.el-form-item__label) {
  color: var(--text-secondary);
}
</style>
