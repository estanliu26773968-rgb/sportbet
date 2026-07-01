<template>
  <div class="balance-overview">
    <div class="overview-header">
      <h2 class="overview-title">账户余额</h2>
      <el-button
        :loading="walletStore.balanceLoading"
        plain
        size="small"
        @click="walletStore.fetchAllBalances()"
      >
        刷新
      </el-button>
    </div>

    <section class="account-block">
      <h3 class="account-block-title">法币账户 · CNY</h3>
      <div class="balance-grid">
        <button
          type="button"
          class="balance-item balance-item--primary balance-item--clickable"
          :class="{ 'balance-item--active': isActive('FIAT', 'available') }"
          @click="emitAction('FIAT', 'available')"
        >
          <span class="balance-label">可用余额</span>
          <span class="balance-value">{{ formatMoney(walletStore.availableBalance, 'CNY') }}</span>
        </button>
        <button
          type="button"
          class="balance-item balance-item--clickable"
          :class="{ 'balance-item--active': isActive('FIAT', 'frozen') }"
          @click="emitAction('FIAT', 'frozen')"
        >
          <span class="balance-label">冻结余额</span>
          <span class="balance-value">{{ formatMoney(walletStore.frozenBalance, 'CNY') }}</span>
        </button>
        <button
          type="button"
          class="balance-item balance-item--clickable"
          :class="{ 'balance-item--active': isActive('FIAT', 'total') }"
          @click="emitAction('FIAT', 'total')"
        >
          <span class="balance-label">总余额</span>
          <span class="balance-value">{{ formatMoney(walletStore.totalBalance, 'CNY') }}</span>
        </button>
      </div>
    </section>

    <section class="account-block">
      <h3 class="account-block-title">USDT 账户（各链合计）</h3>
      <div class="balance-grid">
        <button
          type="button"
          class="balance-item balance-item--usdt balance-item--clickable"
          :class="{ 'balance-item--active': isActive('USDT', 'available') }"
          @click="emitAction('USDT', 'available')"
        >
          <span class="balance-label">可用余额</span>
          <span class="balance-value">{{ formatMoney(walletStore.usdtAvailableBalance, 'USDT') }}</span>
        </button>
        <button
          type="button"
          class="balance-item balance-item--clickable"
          :class="{ 'balance-item--active': isActive('USDT', 'frozen') }"
          @click="emitAction('USDT', 'frozen')"
        >
          <span class="balance-label">冻结余额</span>
          <span class="balance-value">{{ formatMoney(walletStore.usdtFrozenBalance, 'USDT') }}</span>
        </button>
        <button
          type="button"
          class="balance-item balance-item--clickable"
          :class="{ 'balance-item--active': isActive('USDT', 'total') }"
          @click="emitAction('USDT', 'total')"
        >
          <span class="balance-label">总余额</span>
          <span class="balance-value">{{ formatMoney(walletStore.usdtTotalBalance, 'USDT') }}</span>
        </button>
      </div>

      <div class="chain-balance-grid">
        <button
          v-for="item in chainOptions"
          :key="item.value"
          type="button"
          class="chain-balance-item chain-balance-item--clickable"
          :class="{ 'chain-balance-item--active': isActive('USDT', 'chain', item.value) }"
          @click="emitAction('USDT', 'chain', item.value)"
        >
          <span class="chain-balance-label">{{ item.label }}</span>
          <span class="chain-balance-value">
            {{ formatMoney(walletStore.usdtChainBalance(item.value).availableBalance, 'USDT') }}
          </span>
        </button>
      </div>

      <p class="account-hint">提款按链扣款，须使用该链可用余额（含手续费）；上方合计为 TRC20/ERC20/BEP20 之和。</p>
    </section>
  </div>
</template>

<script setup>
import { useWalletStore } from '@/stores/wallet'
import { formatMoney } from '@/utils/format'
import { CHAIN_TYPE_OPTIONS } from '@/utils/withdrawLabels'

const props = defineProps({
  activeSelection: {
    type: Object,
    default: null,
  },
})

const emit = defineEmits(['select'])

const walletStore = useWalletStore()
const chainOptions = CHAIN_TYPE_OPTIONS

function isActive(account, kind, chainType) {
  const active = props.activeSelection
  if (!active || active.account !== account || active.kind !== kind) {
    return false
  }
  if (kind === 'chain') {
    return active.chainType === chainType
  }
  return !chainType
}

function emitAction(account, kind, chainType) {
  emit('select', { account, kind, chainType })
}
</script>

<style scoped lang="scss">
.balance-overview {
  padding: 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.overview-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.overview-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.account-block {
  padding-top: 4px;
  margin-bottom: 16px;

  &:last-child {
    margin-bottom: 0;
  }
}

.account-block-title {
  margin: 0 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-secondary);
}

.balance-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.balance-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px;
  background: var(--bg-elevated);
  border: 1px solid transparent;
  border-radius: var(--border-radius);
  text-align: left;
  font: inherit;
  color: inherit;
  appearance: none;

  &--clickable {
    cursor: pointer;
    transition: background 0.2s, border-color 0.2s, transform 0.15s;

    &:hover {
      background: var(--bg-hover);
      transform: translateY(-1px);
    }

    &:focus-visible {
      outline: 2px solid rgba(0, 231, 1, 0.45);
      outline-offset: 2px;
    }
  }

  &--active {
    background: rgba(0, 231, 1, 0.06);
    border-color: rgba(0, 231, 1, 0.35);
  }

  &--primary {
    border-color: rgba(0, 231, 1, 0.2);

    &.balance-item--active {
      border-color: rgba(0, 231, 1, 0.45);
    }
  }

  &--usdt {
    border-color: rgba(64, 158, 255, 0.25);

    &.balance-item--active {
      background: rgba(64, 158, 255, 0.08);
      border-color: rgba(64, 158, 255, 0.45);
    }
  }
}

.balance-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.balance-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;

  .balance-item--primary & {
    color: var(--color-success);
  }

  .balance-item--usdt & {
    color: #409eff;
  }
}

.chain-balance-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-top: 10px;
}

.chain-balance-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  background: rgba(64, 158, 255, 0.06);
  border: 1px solid rgba(64, 158, 255, 0.12);
  border-radius: var(--border-radius);
  text-align: left;
  font: inherit;
  color: inherit;
  appearance: none;

  &--clickable {
    cursor: pointer;
    transition: background 0.2s, border-color 0.2s, transform 0.15s;

    &:hover {
      background: rgba(64, 158, 255, 0.12);
      transform: translateY(-1px);
    }

    &:focus-visible {
      outline: 2px solid rgba(64, 158, 255, 0.45);
      outline-offset: 2px;
    }
  }

  &--active {
    background: rgba(64, 158, 255, 0.16);
    border-color: rgba(64, 158, 255, 0.4);
  }
}

.chain-balance-label {
  font-size: 11px;
  color: var(--text-secondary);
}

.chain-balance-value {
  font-size: 14px;
  font-weight: 600;
  color: #409eff;
  font-variant-numeric: tabular-nums;
}

.account-hint {
  margin: 10px 0 0;
  font-size: 12px;
  color: var(--text-secondary);
}

@media (max-width: 768px) {
  .balance-grid,
  .chain-balance-grid {
    grid-template-columns: 1fr;
  }
}
</style>
