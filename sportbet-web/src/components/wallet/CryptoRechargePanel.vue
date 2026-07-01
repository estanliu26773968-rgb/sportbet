<template>
  <div class="crypto-recharge-panel">
    <h3 class="panel-title">USDT 充值</h3>
    <p class="panel-desc">向专属链上地址转入 USDT，确认后自动入账（开发环境可使用模拟到账联调）。</p>

    <el-form label-position="top">
      <el-form-item label="链类型 / 当前网络">
        <el-select v-model="chainType" class="full-width" @change="loadAddress">
          <el-option
            v-for="item in chainOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
    </el-form>

    <div v-loading="addressLoading" class="address-card">
      <template v-if="addressInfo">
        <div class="network-badge">当前网络：{{ chainType }}</div>

        <div v-if="qrDataUrl" class="qr-wrap">
          <img :src="qrDataUrl" alt="充值地址二维码" class="qr-image">
        </div>

        <div class="address-row">
          <span class="address-label">充值地址</span>
          <div class="address-actions">
            <el-button size="small" plain @click="copyAddress">复制地址</el-button>
            <el-button
              v-if="isDev"
              size="small"
              type="warning"
              plain
              @click="openMockDialog"
            >
              模拟到账（DEV）
            </el-button>
          </div>
        </div>
        <p class="address-value">{{ addressInfo.address }}</p>
        <p class="address-meta">
          币种 {{ addressInfo.currency || 'USDT' }} ·
          需 {{ addressInfo.requiredConfirmations ?? '—' }} 次链上确认
        </p>
      </template>
      <el-empty v-else-if="!addressLoading" description="暂无充值地址" />
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="充值说明"
      :description="rechargeHint"
      class="recharge-alert"
    />

    <div class="history-header">
      <h4 class="history-title">最近 USDT 充值</h4>
      <el-button size="small" plain :loading="historyLoading" @click="loadHistory">
        刷新
      </el-button>
    </div>

    <el-table
      v-loading="historyLoading"
      :data="historyRecords"
      stripe
      class="history-table"
      size="small"
    >
      <el-table-column prop="rechargeNo" label="单号" min-width="120" show-overflow-tooltip />
      <el-table-column prop="amount" label="金额" width="100" align="right">
        <template #default="{ row }">{{ formatMoney(row.amount, 'USDT') }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusMeta(row).tagType" size="small" effect="dark">
            {{ statusMeta(row).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="时间" min-width="140">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!historyLoading && !historyRecords.length" description="暂无 USDT 充值记录" />

    <el-dialog
      v-model="mockDialogVisible"
      title="模拟 USDT 到账（DEV）"
      width="420px"
      destroy-on-close
    >
      <p class="mock-dialog-desc">
        将模拟一笔 {{ chainType }} 链上充值，走与真实回调相同的入账流程（usdt_recharge → wallet_ledger → wallet_account）。
      </p>
      <el-form label-position="top">
        <el-form-item label="充值金额 (USDT)">
          <el-input-number
            v-model="mockAmount"
            :min="1"
            :precision="4"
            :step="10"
            class="full-width"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="mockDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="mockSubmitting" @click="submitMockRecharge">
          确认模拟到账
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import dayjs from 'dayjs'
import QRCode from 'qrcode'
import { ElMessage } from 'element-plus'
import * as cryptoApi from '@/api/crypto'
import { formatMoney } from '@/utils/format'
import { getCryptoRechargeStatusMeta } from '@/utils/cryptoLabels'
import { CHAIN_TYPE_OPTIONS } from '@/utils/withdrawLabels'
import { useWalletStore } from '@/stores/wallet'

const emit = defineEmits(['recharged'])

const walletStore = useWalletStore()
const isDev = import.meta.env.DEV
const chainOptions = CHAIN_TYPE_OPTIONS
const chainType = ref('TRC20')
const addressLoading = ref(false)
const addressInfo = ref(null)
const qrDataUrl = ref('')
const historyLoading = ref(false)
const historyRecords = ref([])
const mockDialogVisible = ref(false)
const mockAmount = ref(100)
const mockSubmitting = ref(false)

const rechargeHint = computed(() => (
  isDev
    ? '生产环境请向地址转入真实 USDT。开发环境可点击「模拟到账」走链上回调同等入账流程，无需真实转账。'
    : '向上述地址转入 USDT 后，系统通过链上监听回调入账。'
))

function statusMeta(row) {
  return getCryptoRechargeStatusMeta(row.status, row.statusDesc)
}

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

async function renderQrCode(address) {
  if (!address) {
    qrDataUrl.value = ''
    return
  }
  try {
    qrDataUrl.value = await QRCode.toDataURL(address, {
      width: 168,
      margin: 1,
      color: {
        dark: '#ffffff',
        light: '#00000000',
      },
    })
  } catch {
    qrDataUrl.value = ''
  }
}

async function loadAddress() {
  addressLoading.value = true
  try {
    const response = await cryptoApi.getDepositAddress({ chainType: chainType.value })
    addressInfo.value = response.data.data
    await renderQrCode(addressInfo.value?.address)
  } catch {
    addressInfo.value = null
    qrDataUrl.value = ''
  } finally {
    addressLoading.value = false
  }
}

async function loadHistory() {
  historyLoading.value = true
  try {
    const response = await cryptoApi.getRechargeHistory({
      chainType: chainType.value,
      pageNum: 1,
      pageSize: 5,
    })
    historyRecords.value = response.data.data?.records ?? []
  } catch {
    historyRecords.value = []
  } finally {
    historyLoading.value = false
  }
}

async function refreshAfterRecharge() {
  await walletStore.fetchAllBalances()
  await loadHistory()
  emit('recharged')
}

async function copyAddress() {
  if (!addressInfo.value?.address) {
    return
  }
  try {
    await navigator.clipboard.writeText(addressInfo.value.address)
    ElMessage.success('地址已复制')
  } catch {
    ElMessage.warning('复制失败，请手动选择地址复制')
  }
}

function openMockDialog() {
  mockAmount.value = 100
  mockDialogVisible.value = true
}

async function submitMockRecharge() {
  if (!mockAmount.value || mockAmount.value <= 0) {
    ElMessage.warning('请输入有效充值金额')
    return
  }

  mockSubmitting.value = true
  try {
    const txHash = `MOCK_TX_${Date.now()}`
    await cryptoApi.mockRecharge({
      chainType: chainType.value,
      amount: mockAmount.value,
      txHash,
    })
    ElMessage.success('模拟充值成功')
    mockDialogVisible.value = false
    await refreshAfterRecharge()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error?.message || '模拟充值失败')
  } finally {
    mockSubmitting.value = false
  }
}

watch(chainType, () => {
  loadAddress()
  loadHistory()
})

function setChainType(value) {
  if (!value || chainType.value === value) {
    return
  }
  chainType.value = value
}

onMounted(async () => {
  await loadAddress()
  await loadHistory()
})

defineExpose({
  reload: loadHistory,
  setChainType,
})
</script>

<style scoped lang="scss">
.crypto-recharge-panel {
  padding: 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.panel-title {
  margin: 0 0 6px;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.panel-desc {
  margin: 0 0 16px;
  font-size: 13px;
  color: var(--text-secondary);
}

.full-width {
  width: 100%;
}

.address-card {
  padding: 16px;
  margin-bottom: 12px;
  background: var(--bg-elevated);
  border: 1px solid rgba(64, 158, 255, 0.2);
  border-radius: var(--border-radius);
}

.network-badge {
  display: inline-block;
  padding: 2px 10px;
  margin-bottom: 12px;
  font-size: 12px;
  font-weight: 600;
  color: #409eff;
  background: rgba(64, 158, 255, 0.12);
  border-radius: 999px;
}

.qr-wrap {
  display: flex;
  justify-content: center;
  margin-bottom: 12px;
}

.qr-image {
  width: 168px;
  height: 168px;
  padding: 8px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: var(--border-radius);
}

.address-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.address-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.address-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.address-value {
  margin: 0 0 8px;
  font-size: 13px;
  line-height: 1.5;
  color: var(--text-primary);
  word-break: break-all;
}

.address-meta {
  margin: 0;
  font-size: 12px;
  color: var(--text-secondary);
}

.recharge-alert {
  margin-bottom: 16px;
}

.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.history-title {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.history-table {
  width: 100%;
}

.mock-dialog-desc {
  margin: 0 0 12px;
  font-size: 13px;
  line-height: 1.5;
  color: var(--text-secondary);
}

:deep(.el-form-item__label) {
  color: var(--text-secondary);
}
</style>
