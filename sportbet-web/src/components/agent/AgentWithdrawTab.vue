<template>
  <div class="withdraw-tab">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="代理佣金提现功能开发中"
      description="后端 OpenAPI 暂未提供 /api/agent/withdraw 与提现记录接口。佣金结算后将入账钱包，您可在钱包页查看 AGENT_COMMISSION 类型账变。"
    />

    <div class="balance-card">
      <div class="balance-header">
        <h3 class="balance-title">当前钱包余额</h3>
        <el-button
          :loading="walletStore.balanceLoading"
          plain
          size="small"
          @click="walletStore.fetchBalance()"
        >
          刷新
        </el-button>
      </div>
      <div class="balance-row">
        <span class="balance-label">可用余额</span>
        <span class="balance-value">
          {{ formatMoney(walletStore.availableBalance, walletStore.currency) }}
        </span>
      </div>
      <router-link class="wallet-link" to="/wallet">前往钱包 →</router-link>
    </div>

    <div class="withdraw-form-disabled">
      <el-form label-position="top" disabled>
        <el-form-item label="提现金额">
          <el-input placeholder="功能开发中" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" disabled>提交提现</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'

const walletStore = useWalletStore()

onMounted(() => {
  if (walletStore.availableBalance === null) {
    walletStore.fetchBalance()
  }
})
</script>

<style scoped lang="scss">
.withdraw-tab {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.balance-card {
  padding: 16px;
  background: var(--bg-elevated);
  border-radius: var(--border-radius);
}

.balance-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.balance-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.balance-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}

.balance-label {
  font-size: 13px;
  color: var(--text-secondary);
}

.balance-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-success);
  font-variant-numeric: tabular-nums;
}

.wallet-link {
  display: inline-block;
  margin-top: 12px;
  font-size: 13px;
  color: var(--color-success);
  text-decoration: none;

  &:hover {
    text-decoration: underline;
  }
}

.withdraw-form-disabled {
  padding: 16px;
  background: var(--bg-elevated);
  border-radius: var(--border-radius);
  opacity: 0.6;
}
</style>
