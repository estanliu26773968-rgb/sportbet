<template>
  <div>
    <OrderQueryBar
      v-model:time-range="timeRange"
      :query="query"
      :loading="loading"
      :status-options="CRYPTO_WITHDRAW_STATUS_OPTIONS"
      @search="handleSearch"
      @reset="handleReset"
    />

    <OrderSummaryTable
      :loading="loading"
      :records="records"
      :total="total"
      :page-num="query.pageNum"
      :page-size="query.pageSize"
      :show-win-amount="false"
      :show-biz-type="false"
      action-width="180"
      @page-change="onPageChange"
      @size-change="onSizeChange"
    >
      <template #status="{ row }">
        <el-tag :type="getCryptoWithdrawStatusTagType(row.status)" size="small">
          {{ row.statusDesc || getCryptoWithdrawStatusLabel(row.status) }}
        </el-tag>
      </template>
      <template #actions="{ row }">
        <el-button link type="primary" @click="showTx(row)">查看TXID</el-button>
        <el-button
          v-if="userStore.canWrite && row.status === 1"
          link
          type="success"
          @click="handleMarkPaid(row)"
        >
          确认打款
        </el-button>
      </template>
    </OrderSummaryTable>

    <el-dialog v-model="txDialogVisible" title="链上信息" width="480px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="订单号">{{ txRow?.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="TXID / 链哈希">
          {{ txRow?.extraInfo || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          {{ txRow?.statusDesc || getCryptoWithdrawStatusLabel(txRow?.status) }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as cryptoApi from '@/api/crypto'
import * as withdrawApi from '@/api/withdraw'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import OrderSummaryTable from '@/components/common/OrderSummaryTable.vue'
import {
  CRYPTO_WITHDRAW_STATUS_OPTIONS,
  buildOrderQueryParams,
  createOrderQuery,
  getCryptoWithdrawStatusLabel,
  getCryptoWithdrawStatusTagType,
} from '@/constants/orderStatus'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)
const query = reactive(createOrderQuery())

const txDialogVisible = ref(false)
const txRow = ref(null)

async function fetchList() {
  loading.value = true
  try {
    const res = await cryptoApi.listCryptoWithdraw(buildOrderQueryParams(query, timeRange.value))
    const data = res.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  Object.assign(query, createOrderQuery())
  timeRange.value = null
  fetchList()
}

function onPageChange(page) {
  query.pageNum = page
  fetchList()
}

function onSizeChange(size) {
  query.pageSize = size
  query.pageNum = 1
  fetchList()
}

function showTx(row) {
  txRow.value = row
  txDialogVisible.value = true
}

async function handleMarkPaid(row) {
  try {
    await ElMessageBox.confirm(`确认订单 ${row.orderNo} 已完成 USDT 打款？`, '确认打款', {
      type: 'warning',
    })
  } catch {
    return
  }
  const res = await withdrawApi.auditWithdraw({
    orderNo: row.orderNo,
    withdrawType: 'USDT',
    action: 'MARK_PAID',
    remark: '确认打款',
  })
  ElMessage.success(res.data.data?.message || '打款成功')
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
</style>
