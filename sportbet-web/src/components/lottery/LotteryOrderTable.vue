<template>
  <div class="lottery-order-panel">
    <div class="panel-toolbar">
      <el-select
        v-model="filters.status"
        clearable
        placeholder="订单状态"
        size="small"
        @change="handleFilterChange"
      >
        <el-option
          v-for="item in LOTTERY_ORDER_STATUS"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
    </div>

    <el-table v-loading="loading" :data="records" stripe>
      <el-table-column prop="orderNo" label="订单号" min-width="160" show-overflow-tooltip />
      <el-table-column prop="issueNo" label="期号" width="100" />
      <el-table-column prop="betNumbers" label="投注号码" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ formatBetNumbers(row.betNumbers) }}</template>
      </el-table-column>
      <el-table-column prop="betCount" label="注数" width="70" align="center" />
      <el-table-column prop="multiple" label="倍数" width="70" align="center" />
      <el-table-column prop="amount" label="金额" width="100" align="right">
        <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="chase" label="追号" width="70" align="center">
        <template #default="{ row }">{{ row.chase ? '是' : '否' }}</template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          <OrderStatusTag :status="row.status" :status-desc="row.statusDesc" />
        </template>
      </el-table-column>
      <el-table-column prop="prizeAmount" label="奖金" width="100" align="right">
        <template #default="{ row }">{{ formatMoney(row.prizeAmount) }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="下单时间" min-width="160">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="$emit('view-detail', row.orderNo)">详情</el-button>
          <el-button
            v-if="row.chase && row.chaseNo"
            link
            type="warning"
            @click="$emit('cancel-chase', row.chaseNo)"
          >
            取消追号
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
        @current-change="fetchList"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as lotteryApi from '@/api/lottery'
import OrderStatusTag from '@/components/orders/OrderStatusTag.vue'
import { LOTTERY_ORDER_STATUS, formatBetNumbers } from '@/constants/lottery'
import { formatDateTime, formatMoney } from '@/utils/format'

defineEmits(['view-detail', 'cancel-chase'])

const loading = ref(false)
const records = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const filters = reactive({ status: null })

async function fetchList() {
  loading.value = true
  try {
    const response = await lotteryApi.listOrders({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      status: filters.status ?? undefined,
      lotteryType: 'SSQ',
    })
    records.value = response.data.data?.records ?? []
    total.value = response.data.data?.total ?? 0
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleFilterChange() {
  pageNum.value = 1
  fetchList()
}

function handleSizeChange() {
  pageNum.value = 1
  fetchList()
}

onMounted(fetchList)

defineExpose({ refresh: fetchList })
</script>

<style scoped lang="scss">
.lottery-order-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.panel-toolbar {
  display: flex;
  gap: 12px;
}

.table-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}
</style>
