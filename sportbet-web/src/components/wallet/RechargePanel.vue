<template>

  <div class="recharge-panel">

    <h3 class="panel-title">法币充值</h3>



    <el-form

      ref="formRef"

      :model="form"

      :rules="rules"

      label-position="top"

      @submit.prevent="handleSubmit"

    >

      <el-form-item label="支付渠道" prop="channelCode">

        <el-select

          v-model="form.channelCode"

          placeholder="请选择支付渠道"

          :loading="channelsLoading"

          class="full-width"

        >

          <el-option

            v-for="channel in channels"

            :key="channel.channelCode"

            :label="channelLabel(channel)"

            :value="channel.channelCode"

          />

        </el-select>

      </el-form-item>



      <el-form-item label="充值金额" prop="amount">

        <el-input-number

          v-model="form.amount"

          :min="minAmount"

          :max="maxAmount"

          :precision="2"

          :step="10"

          class="full-width"

        />

      </el-form-item>



      <div class="quick-amounts">

        <el-button

          v-for="amount in quickAmounts"

          :key="amount"

          size="small"

          plain

          @click="form.amount = amount"

        >

          {{ amount }}

        </el-button>

      </div>



      <el-button

        class="submit-btn"

        type="primary"

        :loading="submitting"

        native-type="submit"

      >

        创建充值订单

      </el-button>

    </el-form>



    <el-dialog

      v-model="resultVisible"

      title="充值订单已创建"

      width="420px"

      align-center

    >

      <div v-if="rechargeResult" class="result-body">

        <p><span class="result-label">订单号</span>{{ rechargeResult.orderNo }}</p>

        <p v-if="rechargeResult.expireAt">

          <span class="result-label">过期时间</span>{{ rechargeResult.expireAt }}

        </p>

        <p class="result-hint">

          正在跳转支付页面。若未自动跳转，请点击下方按钮继续支付。

        </p>

        <div class="result-actions">

          <el-button

            v-if="rechargeResult.payUrl"

            type="primary"

            @click="handleGoPay"

          >

            {{ isInternalPay ? '前往模拟收银台' : '前往支付' }}

          </el-button>

          <el-button :loading="orderLoading" @click="checkOrderStatus">

            查询订单状态

          </el-button>

        </div>

        <p v-if="orderStatus" class="order-status">订单状态：{{ orderStatus }}</p>

      </div>

    </el-dialog>

  </div>

</template>



<script setup>

import { computed, onMounted, reactive, ref } from 'vue'

import { useRouter } from 'vue-router'

import { ElMessage } from 'element-plus'

import * as paymentApi from '@/api/payment'

import { getChannelLabel } from '@/utils/paymentLabels'

import { isDevMockPayUrl, navigateToPayment } from '@/utils/paymentPayUrl'

import { useWalletStore } from '@/stores/wallet'



const emit = defineEmits(['recharged', 'order-created'])



const router = useRouter()

const walletStore = useWalletStore()



const formRef = ref()

const channels = ref([])

const channelsLoading = ref(false)

const submitting = ref(false)

const resultVisible = ref(false)

const rechargeResult = ref(null)

const orderLoading = ref(false)

const orderStatus = ref('')



const isInternalPay = computed(() => isDevMockPayUrl(rechargeResult.value?.payUrl))



const form = reactive({

  channelCode: '',

  amount: 100,

})



const quickAmounts = [50, 100, 200, 500, 1000]



const selectedChannel = computed(() => {

  return channels.value.find((item) => item.channelCode === form.channelCode)

})



const minAmount = computed(() => selectedChannel.value?.minAmount ?? 1)

const maxAmount = computed(() => selectedChannel.value?.maxAmount ?? 50000)



const rules = {

  channelCode: [{ required: true, message: '请选择支付渠道', trigger: 'change' }],

  amount: [{ required: true, message: '请输入充值金额', trigger: 'blur' }],

}



function channelLabel(channel) {

  return getChannelLabel(channel)

}



function handleGoPay() {

  if (!rechargeResult.value?.payUrl) {

    return

  }

  resultVisible.value = false

  navigateToPayment(router, rechargeResult.value, {

    amount: form.amount,

    channelCode: form.channelCode,

  })

}



function genIdempotentKey() {

  return `PY_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`

}



async function loadChannels() {

  channelsLoading.value = true

  try {

    const response = await paymentApi.listChannels()

    channels.value = response.data.data ?? []

    if (channels.value.length && !form.channelCode) {

      form.channelCode = channels.value[0].channelCode

    }

  } catch {

    channels.value = []

  } finally {

    channelsLoading.value = false

  }

}



async function handleSubmit() {

  const valid = await formRef.value?.validate().catch(() => false)

  if (!valid) {

    return

  }



  submitting.value = true

  orderStatus.value = ''

  try {

    const response = await paymentApi.createRecharge({

      channelCode: form.channelCode,

      amount: form.amount,

      idempotentKey: genIdempotentKey(),

    })

    rechargeResult.value = response.data.data

    resultVisible.value = true

    ElMessage.success('充值订单创建成功')

    emit('recharged', rechargeResult.value)

    emit('order-created', {

      result: rechargeResult.value,

      amount: form.amount,

      channelCode: form.channelCode,

    })

  } catch {

    // request.js 已统一提示

  } finally {

    submitting.value = false

  }

}



async function checkOrderStatus() {

  if (!rechargeResult.value?.orderNo) {

    return

  }

  orderLoading.value = true

  try {

    const response = await paymentApi.getRechargeOrder(rechargeResult.value.orderNo)

    const order = response.data.data

    orderStatus.value = order?.statusDesc || String(order?.status ?? '未知')

    const paid = order?.status === 2 || order?.statusDesc === '成功'

    if (paid) {

      await walletStore.fetchBalance()

      ElMessage.success('支付成功，余额已更新')

    }

  } catch {

    orderStatus.value = ''

  } finally {

    orderLoading.value = false

  }

}



onMounted(loadChannels)

</script>



<style scoped lang="scss">

.recharge-panel {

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



.full-width {

  width: 100%;

}



.quick-amounts {

  display: flex;

  flex-wrap: wrap;

  gap: 8px;

  margin-bottom: 16px;

}



.submit-btn {

  width: 100%;

  --el-button-bg-color: var(--color-success);

  --el-button-border-color: var(--color-success);

  --el-button-hover-bg-color: #1fff20;

  --el-button-hover-border-color: #1fff20;

}



.result-body {

  p {

    margin: 0 0 10px;

    font-size: 14px;

    color: var(--text-primary);

  }

}



.result-label {

  display: inline-block;

  width: 72px;

  color: var(--text-secondary);

}



.result-hint {

  font-size: 13px !important;

  color: var(--text-secondary) !important;

}



.result-actions {

  display: flex;

  flex-wrap: wrap;

  gap: 8px;

  margin-top: 16px;

}



.order-status {

  margin-top: 12px !important;

  color: var(--color-success) !important;

}



:deep(.el-form-item__label) {

  color: var(--text-secondary);

}

</style>


