<template>
  <div class="order-table-panel">
    <div class="panel-toolbar">
      <el-select
        v-model="filters.status"
        clearable
        placeholder="订单状态"
        size="small"
        @change="handleFilterChange"
      >
        <el-option
          v-for="item in statusOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
      <el-select
        v-model="filters.betType"
        clearable
        placeholder="投注类型"
        size="small"
        @change="handleFilterChange"
      >
        <el-option label="赛前盘" value="PRE_MATCH" />
        <el-option label="滚球" value="LIVE" />
      </el-select>
    </div>

    <el-table v-loading="loading" :data="records" stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="160" show-overflow-tooltip />
      <el-table-column prop="createdAt" label="下单时间" min-width="160">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="betType" label="类型" width="90" />
      <el-table-column prop="totalStake" label="投注额" min-width="100" align="right">
        <template #default="{ row }">{{ formatMoney(row.totalStake) }}</template>
      </el-table-column>
      <el-table-column prop="totalOdds" label="赔率" width="80" align="right">
        <template #default="{ row }">{{ formatOdds(row.totalOdds) }}</template>
      </el-table-column>
      <el-table-column prop="potentialWin" label="预计可赢" min-width="100" align="right">
        <template #default="{ row }">{{ formatMoney(row.potentialWin) }}</template>
      </el-table-column>
      <el-table-column prop="actualWin" label="实际派彩" min-width="100" align="right">
        <template #default="{ row }">{{ formatMoney(row.actualWin) }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <OrderStatusTag
            :status="row.status"
            :status-desc="row.statusDesc"
            :display-status="row.displayStatus"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="80" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="$emit('view-detail', row.orderNo)">
            详情
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="table-pagination">
      <el-pagination
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        small
        @current-change="loadOrders"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import * as sportsbookApi from '@/api/sportsbook'
import OrderStatusTag from '@/components/orders/OrderStatusTag.vue'
import { formatMoney } from '@/utils/format'

defineEmits(['view-detail'])

const records = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const filters = reactive({
  status: null,
  betType: '',
})

const statusOptions = [
  { value: 0, label: '待确认' },
  { value: 1, label: '已冻结' },
  { value: 2, label: '已结算' },
  { value: 3, label: '已取消' },
]

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

function formatOdds(value) {
  if (value == null) return '—'
  return Number(value).toFixed(2)
}

function handleFilterChange() {
  pageNum.value = 1
  loadOrders()
}

function handleSizeChange() {
  pageNum.value = 1
  loadOrders()
}

async function loadOrders() {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    }
    if (filters.status !== null && filters.status !== '') {
      params.status = filters.status
    }
    if (filters.betType) {
      params.betType = filters.betType
    }
    const response = await sportsbookApi.listOrders(params)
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

onMounted(loadOrders)

defineExpose({ reload: loadOrders })
</script>

<style scoped lang="scss">
.order-table-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.panel-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.table-pagination {
  display: flex;
  justify-content: flex-end;
}
</style>
