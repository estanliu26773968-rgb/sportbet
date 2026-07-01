<template>
  <div class="mock-pay-page">
    <header class="gateway-header">
      <div class="brand-block">
        <h1 class="brand-title">SportBet Payment</h1>
        <p class="brand-subtitle">Secure Payment Gateway</p>
      </div>
      <div class="channel-icons">
        <span
          v-for="item in channelIconList"
          :key="item.key"
          class="channel-chip"
          :class="{ active: item.key === activeChannelKey }"
        >
          {{ item.label }}
        </span>
      </div>
    </header>

    <section v-loading="loading" class="gateway-card">
      <PaymentStatus :status="uiStatus" :hint="statusHint" />

      <PaymentCountdown :expire-at="displayExpireAt" />

      <PaymentInfoCard
        :order-no="displayOrderNo"
        :channel-order-no="displayChannelOrderNo"
        :amount="displayAmount"
        :channel-code="displayChannel"
        :order-status-desc="orderStatusDesc"
      />

      <el-alert
        v-if="callbackNotice"
        type="info"
        :closable="false"
        show-icon
        :title="callbackNotice"
      />

      <PaymentActionBar
        :processing="processing"
        :disabled="actionDisabled"
        @success="handleSimulateSuccess"
        @fail="handleSimulateFail"
        @cancel="handleCancel"
      />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as paymentApi from '@/api/payment'
import PaymentActionBar from '@/components/payment/PaymentActionBar.vue'
import PaymentCountdown from '@/components/payment/PaymentCountdown.vue'
import PaymentInfoCard from '@/components/payment/PaymentInfoCard.vue'
import PaymentStatus from '@/components/payment/PaymentStatus.vue'
import {
  getMockGatewaySecrets,
  PAYMENT_CHANNEL_ICONS,
  PAYMENT_UI_STATUS,
} from '@/constants/mockPaymentGateway'
import { buildPaymentCallbackBody } from '@/utils/paymentSign'
import { useWalletStore } from '@/stores/wallet'

const route = useRoute()
const router = useRouter()
const walletStore = useWalletStore()

const loading = ref(false)
const processing = ref(false)
const order = ref(null)
const uiStatus = ref(PAYMENT_UI_STATUS.WAITING)
const callbackNotice = ref('')

const queryOrderNo = computed(() => String(route.query.orderNo || ''))
const queryChannelOrderNo = computed(() => String(route.query.channelOrderNo || ''))
const queryAmount = computed(() => route.query.amount)
const queryChannel = computed(() => String(route.query.channel || route.query.channelCode || ''))
const queryExpireAt = computed(() => String(route.query.expireAt || ''))

const displayOrderNo = computed(() => order.value?.orderNo || queryOrderNo.value)
const displayChannelOrderNo = computed(() => order.value?.channelOrderNo || queryChannelOrderNo.value)
const displayAmount = computed(() => order.value?.amount ?? queryAmount.value)
const displayChannel = computed(() => order.value?.channelCode || queryChannel.value)
const displayExpireAt = computed(() => order.value?.expireAt || queryExpireAt.value)
const activeChannelKey = computed(() => displayChannel.value?.toUpperCase())

const orderStatusDesc = computed(() => {
  if (uiStatus.value === PAYMENT_UI_STATUS.FAILED) return '失败'
  if (uiStatus.value === PAYMENT_UI_STATUS.SUCCESS) return '成功'
  if (uiStatus.value === PAYMENT_UI_STATUS.PROCESSING) return '支付中'
  return order.value?.statusDesc || '待支付'
})

const channelIconList = computed(() => (
  Object.entries(PAYMENT_CHANNEL_ICONS).map(([key, value]) => ({
    key,
    label: value.label,
  }))
))

const actionDisabled = computed(() => (
  processing.value
  || uiStatus.value === PAYMENT_UI_STATUS.SUCCESS
  || !displayOrderNo.value
))

const statusHint = computed(() => {
  if (uiStatus.value === PAYMENT_UI_STATUS.WAITING) {
    return '请选择下方操作模拟第三方支付结果'
  }
  if (uiStatus.value === PAYMENT_UI_STATUS.PROCESSING) {
    return '正在调用 OpenAPI POST /third/payment/callback …'
  }
  if (uiStatus.value === PAYMENT_UI_STATUS.SUCCESS) {
    return '回调已受理，即将返回钱包并刷新余额'
  }
  if (uiStatus.value === PAYMENT_UI_STATUS.FAILED) {
    return '支付失败，未触发资金入账'
  }
  return ''
})

async function loadOrder() {
  if (!queryOrderNo.value) {
    ElMessage.warning('缺少订单号')
    return
  }

  loading.value = true
  try {
    const response = await paymentApi.getRechargeOrder(queryOrderNo.value)
    order.value = response.data.data
    syncUiStatusFromOrder()
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

function syncUiStatusFromOrder() {
  const status = order.value?.status
  if (status === 2) {
    uiStatus.value = PAYMENT_UI_STATUS.SUCCESS
  } else if (status === 3 || status === 4) {
    uiStatus.value = PAYMENT_UI_STATUS.FAILED
  } else if (status === 1) {
    uiStatus.value = PAYMENT_UI_STATUS.PROCESSING
  } else {
    uiStatus.value = PAYMENT_UI_STATUS.WAITING
  }
}

function genThirdOrderNo() {
  return `MOCK_OK_${Date.now()}`
}

async function invokePaymentCallback() {
  const channelCode = displayChannel.value
  const secrets = getMockGatewaySecrets(channelCode)

  if (!secrets) {
    callbackNotice.value = 'OpenAPI 无专用测试回调接口。支付成功（模拟），等待后端 Payment Callback 完成入账。'
    return { ok: false, simulated: true }
  }

  const body = await buildPaymentCallbackBody({
    apiKey: secrets.apiKey,
    merchantNo: secrets.merchantNo,
    orderNo: displayOrderNo.value,
    thirdOrderNo: genThirdOrderNo(),
    amount: displayAmount.value,
    status: 'SUCCESS',
  })

  const response = await paymentApi.submitPaymentCallback(body)
  const payload = response.data
  const accepted = payload?.code === 'SUCCESS' || payload?.message === 'success'
  return { ok: accepted, simulated: false }
}

async function handleSimulateSuccess() {
  processing.value = true
  uiStatus.value = PAYMENT_UI_STATUS.PROCESSING
  callbackNotice.value = ''

  try {
    const result = await invokePaymentCallback()

    if (result.simulated) {
      uiStatus.value = PAYMENT_UI_STATUS.SUCCESS
      ElMessage.success('支付成功（模拟）')
      ElMessage.info('等待后端 Payment Callback 完成入账')
      setTimeout(() => goWallet(true), 1500)
      return
    }

    if (!result.ok) {
      uiStatus.value = PAYMENT_UI_STATUS.WAITING
      ElMessage.error('支付回调未被受理，请稍后重试')
      return
    }

    await loadOrder()
    uiStatus.value = PAYMENT_UI_STATUS.SUCCESS
    await walletStore.fetchBalance()
    ElMessage.success('支付成功，余额已更新')
    setTimeout(() => goWallet(true), 1200)
  } catch {
    uiStatus.value = PAYMENT_UI_STATUS.WAITING
  } finally {
    processing.value = false
  }
}

function handleSimulateFail() {
  uiStatus.value = PAYMENT_UI_STATUS.FAILED
  ElMessage.warning('支付失败')
  setTimeout(() => goWallet(false), 1200)
}

function handleCancel() {
  router.push('/wallet')
}

async function goWallet(refreshBalance) {
  if (refreshBalance) {
    await walletStore.fetchBalance()
  }
  router.push({ path: '/wallet', query: { t: String(Date.now()) } })
}

watch(
  () => route.query.orderNo,
  () => {
    order.value = null
    uiStatus.value = PAYMENT_UI_STATUS.WAITING
    callbackNotice.value = ''
    if (queryOrderNo.value) {
      loadOrder()
    }
  },
)

onMounted(() => {
  if (queryOrderNo.value) {
    loadOrder()
  }
})
</script>

<style scoped lang="scss">
.mock-pay-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-width: 560px;
  margin: 0 auto;
}

.gateway-header {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 8px 0 4px;
}

.brand-title {
  margin: 0 0 4px;
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary);
}

.brand-subtitle {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.channel-icons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.channel-chip {
  padding: 6px 12px;
  font-size: 12px;
  color: var(--text-secondary);
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 999px;

  &.active {
    color: var(--color-success);
    border-color: rgba(0, 231, 1, 0.35);
    background: rgba(0, 231, 1, 0.08);
  }
}

.gateway-card {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 24px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}
</style>
