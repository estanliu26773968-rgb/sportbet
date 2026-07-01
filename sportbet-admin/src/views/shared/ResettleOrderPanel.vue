<template>
  <div>
    <OrderQueryBar
      v-model:time-range="timeRange"
      :query="query"
      :loading="loading"
      :show-status="showStatus"
      :status-options="statusOptions"
      @search="handleSearch"
      @reset="handleReset"
    />

    <OrderSummaryTable
      :loading="loading"
      :records="records"
      :total="total"
      :page-num="query.pageNum"
      :page-size="query.pageSize"
      :show-win-amount="showWinAmount"
      :show-biz-type="showBizType"
      :action-width="actionWidth"
      @page-change="onPageChange"
      @size-change="onSizeChange"
    >
      <template v-if="$slots.status" #status="scope">
        <slot name="status" v-bind="scope" />
      </template>
      <template v-if="showResettle && userStore.canWrite" #actions="{ row }">
        <el-button link type="warning" @click="handleResettle(row.orderNo)">重结算</el-button>
        <slot name="actions" :row="row" />
      </template>
    </OrderSummaryTable>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import OrderSummaryTable from '@/components/common/OrderSummaryTable.vue'
import { useUserStore } from '@/stores/user'
import { buildOrderQueryParams, createOrderQuery } from '@/constants/orderStatus'

const props = defineProps({
  fetchFn: { type: Function, required: true },
  resettleFn: { type: Function, default: null },
  showResettle: { type: Boolean, default: true },
  showStatus: { type: Boolean, default: false },
  showWinAmount: { type: Boolean, default: true },
  showBizType: { type: Boolean, default: true },
  statusOptions: { type: Array, default: () => [] },
  actionWidth: { type: Number, default: 120 },
})

const userStore = useUserStore()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)
const query = reactive(createOrderQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await props.fetchFn(buildOrderQueryParams(query, timeRange.value))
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

async function handleResettle(orderNo) {
  if (!props.resettleFn) return
  await ElMessageBox.confirm(`确定对订单 ${orderNo} 触发重结算？`, '重结算', { type: 'warning' })
  await props.resettleFn({ orderNo })
  ElMessage.success('已触发重结算')
  fetchList()
}

onMounted(fetchList)
</script>
