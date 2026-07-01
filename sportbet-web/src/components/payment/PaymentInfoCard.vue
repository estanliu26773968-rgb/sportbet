<template>
  <section class="payment-info-card">
    <div class="channel-badge">
      <el-icon class="channel-icon">
        <component :is="channelIcon" />
      </el-icon>
      <span class="channel-name">{{ channelLabel }}</span>
    </div>

    <dl class="info-list">
      <div class="info-row">
        <dt>订单号</dt>
        <dd>{{ orderNo || '—' }}</dd>
      </div>
      <div class="info-row">
        <dt>渠道订单号</dt>
        <dd>{{ channelOrderNo || '—' }}</dd>
      </div>
      <div class="info-row">
        <dt>支付金额</dt>
        <dd class="amount-value">{{ amountText }}</dd>
      </div>
      <div class="info-row">
        <dt>支付渠道</dt>
        <dd>{{ channelLabel }}</dd>
      </div>
      <div class="info-row">
        <dt>订单状态</dt>
        <dd>{{ orderStatusText }}</dd>
      </div>
    </dl>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { ChatDotRound, Coin, CreditCard, Wallet } from '@element-plus/icons-vue'
import { formatMoney } from '@/utils/format'
import { getChannelDisplayName } from '@/utils/paymentLabels'
import { PAYMENT_CHANNEL_ICONS } from '@/constants/mockPaymentGateway'

const props = defineProps({
  orderNo: { type: String, default: '' },
  channelOrderNo: { type: String, default: '' },
  amount: { type: [Number, String], default: null },
  channelCode: { type: String, default: '' },
  orderStatusDesc: { type: String, default: '' },
})

const channelLabel = computed(() => {
  if (!props.channelCode) return '—'
  return getChannelDisplayName({ channelCode: props.channelCode, channelType: props.channelCode })
})

const amountText = computed(() => {
  if (props.amount == null || props.amount === '') return '—'
  return formatMoney(props.amount)
})

const orderStatusText = computed(() => props.orderStatusDesc || '—')

const channelIcon = computed(() => {
  const key = props.channelCode?.toUpperCase()
  const iconName = PAYMENT_CHANNEL_ICONS[key]?.icon || 'wallet'
  const map = {
    'bank-card': CreditCard,
    wallet: Wallet,
    'chat-dot-round': ChatDotRound,
    coin: Coin,
  }
  return map[iconName] || Wallet
})
</script>

<style scoped lang="scss">
.payment-info-card {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.channel-badge {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: rgba(0, 231, 1, 0.06);
  border: 1px solid rgba(0, 231, 1, 0.18);
  border-radius: var(--border-radius);
}

.channel-icon {
  font-size: 28px;
  color: var(--color-success);
}

.channel-name {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.info-list {
  margin: 0;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);

  &:last-child {
    border-bottom: none;
  }

  dt {
    margin: 0;
    font-size: 13px;
    color: var(--text-secondary);
  }

  dd {
    margin: 0;
    font-size: 14px;
    color: var(--text-primary);
    text-align: right;
    word-break: break-all;
  }
}

.amount-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-success);
}
</style>
