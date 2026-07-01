<template>
  <div>
    <el-alert
      v-if="!userStore.canWrite"
      type="info"
      :closable="false"
      show-icon
      title="当前角色仅可查看，人工调账需 ADMIN 或 OPERATOR 权限。"
      class="perm-alert"
    />

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="100px"
      class="adjust-form"
      @submit.prevent
    >
      <el-form-item label="用户ID" prop="userId">
        <el-input
          v-model="form.userId"
          placeholder="请输入用户ID"
          clearable
          style="width: 240px"
        />
      </el-form-item>
      <el-form-item label="账户类型" prop="accountType">
        <el-select v-model="form.accountType" style="width: 240px" @change="handleAccountTypeChange">
          <el-option
            v-for="item in ACCOUNT_TYPE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="币种" prop="currency">
        <el-input v-model="form.currency" disabled style="width: 240px" />
      </el-form-item>
      <el-form-item v-if="form.accountType === 'USDT'" label="链类型" prop="chainType">
        <el-select v-model="form.chainType" placeholder="请选择链" style="width: 240px">
          <el-option label="TRC20" value="TRC20" />
          <el-option label="ERC20" value="ERC20" />
        </el-select>
      </el-form-item>
      <el-form-item label="调账方向" prop="direction">
        <el-radio-group v-model="form.direction">
          <el-radio value="IN">加款</el-radio>
          <el-radio value="OUT">扣款</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="调账金额" prop="amount">
        <el-input
          v-model="form.amount"
          placeholder="请输入金额"
          clearable
          style="width: 240px"
        />
      </el-form-item>
      <el-form-item label="调账原因" prop="reason">
        <el-input
          v-model="form.reason"
          type="textarea"
          :rows="3"
          placeholder="请填写调账原因，将写入账变备注"
          maxlength="200"
          show-word-limit
          style="width: 480px"
        />
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          :loading="submitting"
          :disabled="!userStore.canWrite"
          @click="handleSubmit"
        >
          提交调账
        </el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as walletApi from '@/api/wallet'
import { ACCOUNT_TYPE_OPTIONS } from '@/constants/ledgerBizType'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  userId: '',
  accountType: 'FIAT',
  currency: 'CNY',
  chainType: '',
  direction: 'IN',
  amount: '',
  reason: '',
})

const rules = {
  userId: [{ required: true, message: '请输入用户ID', trigger: 'blur' }],
  accountType: [{ required: true, message: '请选择账户类型', trigger: 'change' }],
  direction: [{ required: true, message: '请选择调账方向', trigger: 'change' }],
  amount: [
    { required: true, message: '请输入调账金额', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        const num = Number(value)
        if (!value || Number.isNaN(num) || num <= 0) {
          callback(new Error('金额必须大于 0'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
  reason: [{ required: true, message: '请填写调账原因', trigger: 'blur' }],
}

function handleAccountTypeChange(value) {
  form.currency = value === 'USDT' ? 'USDT' : 'CNY'
  if (value !== 'USDT') {
    form.chainType = ''
  }
}

async function handleSubmit() {
  if (!userStore.canWrite) {
    return
  }
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  const directionLabel = form.direction === 'IN' ? '加款' : '扣款'
  try {
    await ElMessageBox.confirm(
      `确认对用户 ${form.userId} 执行${directionLabel} ${form.amount} ${form.currency}？`,
      '人工调账确认',
      { type: 'warning' },
    )
  } catch {
    return
  }

  submitting.value = true
  try {
    const payload = {
      userId: Number(form.userId),
      accountType: form.accountType,
      currency: form.currency,
      direction: form.direction,
      amount: Number(form.amount),
      reason: form.reason.trim(),
    }
    if (form.accountType === 'USDT' && form.chainType) {
      payload.chainType = form.chainType
    }
    const res = await walletApi.manualAdjust(payload)
    ElMessage.success(res.data.data?.message || '调账成功')
    handleReset()
  } finally {
    submitting.value = false
  }
}

function handleReset() {
  form.userId = ''
  form.accountType = 'FIAT'
  form.currency = 'CNY'
  form.chainType = ''
  form.direction = 'IN'
  form.amount = ''
  form.reason = ''
  formRef.value?.clearValidate()
}
</script>

<style scoped lang="scss">
.perm-alert {
  margin-bottom: 16px;
}

.adjust-form {
  max-width: 640px;
  padding-top: 8px;
}
</style>
