<template>
  <div class="wallet-page">
    <header class="page-header">
      <h1 class="page-title">我的钱包</h1>
      <p class="page-desc">管理法币与 USDT 账户、充值、提款与账变流水</p>
    </header>

    <BalanceOverview
      :active-selection="activeBalanceSelection"
      @select="handleBalanceSelect"
    />

    <div class="wallet-tabs">
      <button
        type="button"
        class="wallet-tab"
        :class="{ active: activeTab === 'recharge' }"
        @click="activeTab = 'recharge'"
      >
        充值
      </button>
      <button
        type="button"
        class="wallet-tab"
        :class="{ active: activeTab === 'withdraw' }"
        @click="activeTab = 'withdraw'"
      >
        提款
      </button>
    </div>

    <div ref="walletGridRef" class="wallet-grid">
      <RechargeTabs
        v-if="activeTab === 'recharge'"
        ref="rechargeTabsRef"
        @order-created="handleOrderCreated"
        @recharged="handleRecharged"
      />
      <WithdrawPanel
        v-else
        ref="withdrawPanelRef"
        @withdrawn="handleWithdrawn"
      />
      <LedgerTable ref="ledgerRef" />
    </div>

    <WithdrawHistoryTable
      v-if="activeTab === 'withdraw'"
      ref="withdrawHistoryRef"
      class="withdraw-history-block"
    />
  </div>
</template>

<script setup>
import { nextTick, onActivated, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BalanceOverview from '@/components/wallet/BalanceOverview.vue'
import LedgerTable from '@/components/wallet/LedgerTable.vue'
import RechargeTabs from '@/components/wallet/RechargeTabs.vue'
import WithdrawHistoryTable from '@/components/wallet/WithdrawHistoryTable.vue'
import WithdrawPanel from '@/components/wallet/WithdrawPanel.vue'
import { navigateToPayment } from '@/utils/paymentPayUrl'
import { useWalletStore } from '@/stores/wallet'

const router = useRouter()
const route = useRoute()
const walletStore = useWalletStore()
const ledgerRef = ref()
const withdrawHistoryRef = ref()
const rechargeTabsRef = ref()
const withdrawPanelRef = ref()
const walletGridRef = ref()
const activeTab = ref('recharge')
const activeBalanceSelection = ref(null)

function scrollToWalletGrid() {
  walletGridRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function handleBalanceSelect(payload) {
  activeBalanceSelection.value = payload
  const { account, kind, chainType } = payload

  if (kind === 'available' || kind === 'chain') {
    activeTab.value = 'recharge'
    nextTick(() => {
      if (account === 'USDT') {
        rechargeTabsRef.value?.setMode('usdt')
        if (chainType) {
          rechargeTabsRef.value?.setChainType(chainType)
        }
      } else {
        rechargeTabsRef.value?.setMode('fiat')
      }
      scrollToWalletGrid()
    })
    return
  }

  if (kind === 'frozen') {
    activeTab.value = account === 'USDT' ? 'withdraw' : 'recharge'
    nextTick(() => {
      if (account === 'USDT') {
        if (chainType) {
          withdrawPanelRef.value?.setChainType(chainType)
        }
      }
      ledgerRef.value?.applyScopeFilter({
        account,
        kind: 'frozen',
        chainType,
      })
      scrollToWalletGrid()
    })
    return
  }

  nextTick(() => {
    ledgerRef.value?.applyScopeFilter({
      account,
      kind: 'total',
      chainType,
    })
    scrollToWalletGrid()
  })
}

function refreshWalletData() {
  walletStore.fetchAllBalances()
  ledgerRef.value?.reload()
  withdrawHistoryRef.value?.reload()
}

function handleOrderCreated(payload) {
  if (!payload?.result?.payUrl) {
    return
  }
  navigateToPayment(router, payload.result, {
    amount: payload.amount,
    channelCode: payload.channelCode,
  })
}

function handleRecharged() {
  refreshWalletData()
}

function handleWithdrawn() {
  refreshWalletData()
}

watch(
  () => route.fullPath,
  (path) => {
    if (path.startsWith('/wallet')) {
      refreshWalletData()
    }
  },
)

watch(activeTab, (tab) => {
  if (tab === 'withdraw') {
    withdrawHistoryRef.value?.reload()
  }
})

onMounted(refreshWalletData)
onActivated(refreshWalletData)
</script>

<style scoped lang="scss">
.wallet-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  padding: 4px 0;
}

.page-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.wallet-tabs {
  display: flex;
  gap: 8px;
}

.wallet-tab {
  padding: 8px 20px;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-secondary);
  cursor: pointer;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 999px;
  transition: color 0.2s, border-color 0.2s, background 0.2s;

  &.active {
    color: var(--color-success);
    background: rgba(0, 231, 1, 0.08);
    border-color: rgba(0, 231, 1, 0.35);
  }
}

.wallet-grid {
  display: grid;
  grid-template-columns: minmax(280px, 360px) 1fr;
  gap: 16px;
  align-items: stretch;
}

.withdraw-history-block {
  margin-top: 0;
}

@media (max-width: 1024px) {
  .wallet-grid {
    grid-template-columns: 1fr;
  }
}
</style>
