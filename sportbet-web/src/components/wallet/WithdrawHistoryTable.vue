<template>
  <div class="withdraw-history">
    <div class="history-header">
      <h3 class="panel-title">最近提款记录</h3>
      <el-select
        v-model="chainType"
        clearable
        placeholder="全部链"
        size="small"
        class="chain-filter"
        @change="handleFilterChange"
      >
        <el-option
          v-for="item in chainOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
    </div>

    <el-alert
      v-if="!historyAvailable"
      type="info"
      :closable="false"
      show-icon
      title="法币提款记录"
      description="OpenAPI 暂无 GET /api/withdraw/list。下方为 USDT 提款记录（GET /api/crypto/withdraw/history）。"
      class="history-hint"
    />

    <el-table
      v-loading="loading"
      :data="records"
      stripe
      class="history-table"
      @row-click="handleRowClick"
    >
      <el-table-column prop="withdrawNo" label="提款单号" min-width="150" show-overflow-tooltip />
      <el-table-column prop="chainType" label="链" width="80" />
      <el-table-column prop="amount" label="金额" min-width="100" align="right">
        <template #default="{ row }">
          {{ formatMoney(row.amount) }}
        </template>
      </el-table-column>
      <el-table-column prop="fee" label="手续费" min-width="90" align="right">
        <template #default="{ row }">
          {{ formatMoney(row.fee) }}
        </template>
      </el-table-column>
      <el-table-column prop="actualAmount" label="实际到账" min-width="100" align="right">
        <template #default="{ row }">
          {{ formatMoney(row.actualAmount) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" min-width="100">
        <template #default="{ row }">
          <el-tag
            :type="statusMeta(row).tagType"
            size="small"
            effect="dark"
          >
            {{ statusMeta(row).label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="150">
        <template #default="{ row }">
          {{ formatTime(row.createdAt) }}
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && !records.length" description="暂无 USDT 提款记录" />

    <div v-if="total > 0" class="history-pagination">
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        small
        @current-change="loadHistory"
        @size-change="handleSizeChange"
      />
    </div>

    <WithdrawDetailDialog
      v-model:visible="detailVisible"
      :record="selectedRecord"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import * as withdrawApi from '@/api/withdraw'
import { WITHDRAW_API } from '@/api/withdraw'
import WithdrawDetailDialog from '@/components/wallet/WithdrawDetailDialog.vue'
import { formatMoney } from '@/utils/format'
import { CHAIN_TYPE_OPTIONS, getWithdrawStatusMeta } from '@/utils/withdrawLabels'

const records = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const chainType = ref('')
const loading = ref(false)
const detailVisible = ref(false)
const selectedRecord = ref(null)

const historyAvailable = WITHDRAW_API.cryptoHistory
const chainOptions = CHAIN_TYPE_OPTIONS

function statusMeta(row) {
  return getWithdrawStatusMeta(row.status, row.statusDesc)
}

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

function handleFilterChange() {
  pageNum.value = 1
  loadHistory()
}

function handleSizeChange() {
  pageNum.value = 1
  loadHistory()
}

function handleRowClick(row) {
  selectedRecord.value = row
  detailVisible.value = true
}

async function loadHistory() {
  if (!historyAvailable) {
    records.value = []
    total.value = 0
    return
  }

  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    }
    if (chainType.value) {
      params.chainType = chainType.value
    }
    const response = await withdrawApi.getCryptoWithdrawHistory(params)
    const data = response.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(loadHistory)

defineExpose({ reload: loadHistory })
</script>

<style scoped lang="scss">
.withdraw-history {
  padding: 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.panel-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
}

.chain-filter {
  width: 120px;
}

.history-hint {
  margin-bottom: 12px;
}

.history-table {
  width: 100%;
  cursor: pointer;
}

.history-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
