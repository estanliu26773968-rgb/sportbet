<template>
  <div>
    <OrderQueryBar
      v-model:time-range="timeRange"
      :query="query"
      :loading="loading"
      :show-status="false"
      @search="handleSearch"
      @reset="handleReset"
    />

    <OrderSummaryTable
      :loading="loading"
      :records="records"
      :total="total"
      :page-num="query.pageNum"
      :page-size="query.pageSize"
      action-width="200"
      @page-change="onPageChange"
      @size-change="onSizeChange"
    >
      <template #actions="{ row }">
        <el-button link type="primary" @click="openDetail(row.orderNo)">详情</el-button>
        <el-button
          v-if="userStore.canWrite"
          link
          type="warning"
          @click="handleResettle(row.orderNo)"
        >
          重结算
        </el-button>
      </template>
    </OrderSummaryTable>

    <el-drawer v-model="drawerVisible" title="体育注单详情" size="640px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail">
          <h4 class="sub-title">订单信息</h4>
          <el-descriptions :column="2" border>
            <el-descriptions-item
              v-for="(val, key) in detail.order || {}"
              :key="key"
              :label="String(key)"
            >
              {{ formatValue(val) }}
            </el-descriptions-item>
          </el-descriptions>

          <h4 v-if="detail.match" class="sub-title">赛事信息</h4>
          <el-descriptions v-if="detail.match" :column="2" border>
            <el-descriptions-item
              v-for="(val, key) in detail.match"
              :key="key"
              :label="String(key)"
            >
              {{ formatValue(val) }}
            </el-descriptions-item>
          </el-descriptions>

          <h4 class="sub-title">投注明细</h4>
          <el-table :data="detail.details || []" stripe border size="small">
            <el-table-column
              v-for="col in detailColumns"
              :key="col"
              :prop="col"
              :label="col"
              min-width="100"
              show-overflow-tooltip
            />
          </el-table>
          <el-empty v-if="!detail.details?.length" description="暂无明细" />
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as sportsbookApi from '@/api/sportsbook'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import OrderSummaryTable from '@/components/common/OrderSummaryTable.vue'
import { useUserStore } from '@/stores/user'
import { buildOrderQueryParams, createOrderQuery } from '@/constants/orderStatus'
import { formatDateTime, formatMoney } from '@/utils/format'

const userStore = useUserStore()
const loading = ref(false)
const records = ref([])
const total = ref(0)
const timeRange = ref(null)
const query = reactive(createOrderQuery())

const drawerVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

const detailColumns = computed(() => {
  const first = detail.value?.details?.[0]
  return first ? Object.keys(first).slice(0, 8) : []
})

function formatValue(val) {
  if (val === null || val === undefined) return '—'
  if (typeof val === 'number' && String(val).includes('.')) {
    return formatMoney(val)
  }
  if (typeof val === 'string' && val.match(/^\d{4}-\d{2}-\d{2}/)) {
    return formatDateTime(val)
  }
  return String(val)
}

async function fetchList() {
  loading.value = true
  try {
    const res = await sportsbookApi.listSportsbookOrders(buildOrderQueryParams(query, timeRange.value))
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

async function openDetail(orderNo) {
  drawerVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    const res = await sportsbookApi.getSportsbookDetail(orderNo)
    detail.value = res.data.data
  } finally {
    detailLoading.value = false
  }
}

async function handleResettle(orderNo) {
  await ElMessageBox.confirm(`确定对订单 ${orderNo} 触发重结算？`, '重结算', { type: 'warning' })
  await sportsbookApi.resettleSportsbook({ orderNo })
  ElMessage.success('已触发重结算')
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.sub-title {
  margin: 16px 0 12px;
  font-size: 14px;
  color: var(--text-secondary);
  &:first-child {
    margin-top: 0;
  }
}
</style>
