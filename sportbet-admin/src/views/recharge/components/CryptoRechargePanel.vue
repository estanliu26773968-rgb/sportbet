<template>
  <div>
    <OrderQueryBar
      v-model:time-range="timeRange"
      :query="query"
      :loading="loading"
      :show-status="false"
      @search="handleSearch"
      @reset="handleReset"
    >
      <template #extra>
        <el-button
          v-if="userStore.canWrite"
          type="warning"
          :disabled="!selectedOrderNo"
          @click="handleResend"
        >
          重推链上回调
        </el-button>
      </template>
    </OrderQueryBar>

    <OrderSummaryTable
      :loading="loading"
      :records="records"
      :total="total"
      :page-num="query.pageNum"
      :page-size="query.pageSize"
      :show-win-amount="false"
      action-width="120"
      @page-change="onPageChange"
      @size-change="onSizeChange"
    >
      <template #status="{ row }">
        {{ row.statusDesc || row.status || '—' }}
      </template>
      <template #actions="{ row }">
        <el-button
          link
          type="primary"
          @click="selectedOrderNo = row.orderNo"
        >
          选中
        </el-button>
      </template>
    </OrderSummaryTable>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as cryptoApi from '@/api/crypto'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import OrderSummaryTable from '@/components/common/OrderSummaryTable.vue'
import { useUserStore } from '@/stores/user'
import { buildOrderQueryParams, createOrderQuery } from '@/constants/orderStatus'

const userStore = useUserStore()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)
const selectedOrderNo = ref('')
const query = reactive(createOrderQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await cryptoApi.listCryptoRecharge(buildOrderQueryParams(query, timeRange.value))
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
  selectedOrderNo.value = ''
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

async function handleResend() {
  if (!selectedOrderNo.value) return
  await ElMessageBox.confirm(`确定重推 ${selectedOrderNo.value} 的链上回调？`, '重推回调', { type: 'warning' })
  await cryptoApi.resendCryptoCallback(selectedOrderNo.value)
  ElMessage.success('链上回调已重推')
}

onMounted(fetchList)
</script>
