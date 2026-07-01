<template>
  <div>
    <OrderQueryBar
      v-model:time-range="timeRange"
      :query="query"
      :loading="loading"
      :status-options="FIAT_WITHDRAW_STATUS_OPTIONS"
      @search="handleSearch"
      @reset="handleReset"
    />

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="orderNo" label="订单号" min-width="170" show-overflow-tooltip />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="channelId" label="渠道ID" width="100" />
      <el-table-column prop="amount" label="提款金额" min-width="120">
        <template #default="{ row }">{{ formatMoney(row.amount, row.currency === 'USDT' ? 'USDT' : 'CNY') }}</template>
      </el-table-column>
      <el-table-column prop="fee" label="手续费" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.fee, row.currency === 'USDT' ? 'USDT' : 'CNY') }}</template>
      </el-table-column>
      <el-table-column prop="actualAmount" label="实际打款" min-width="120">
        <template #default="{ row }">
          {{ row.actualAmount != null ? formatMoney(row.actualAmount, row.currency === 'USDT' ? 'USDT' : 'CNY') : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="currency" label="币种" width="80" />
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getFiatWithdrawStatusTagType(row.status)" size="small">
            {{ row.statusDesc || getFiatWithdrawStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="auditAt" label="审核时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.auditAt) }}</template>
      </el-table-column>
      <el-table-column prop="paidAt" label="打款时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.paidAt) }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="申请时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.orderNo)">详情</el-button>
          <el-button
            v-if="userStore.canWrite && row.status === 1"
            link
            type="success"
            @click="handleMarkPaid(row)"
          >
            确认打款
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="fetchList"
        @size-change="handleSizeChange"
      />
    </div>

    <el-drawer v-model="drawerVisible" title="法币提款详情" size="560px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单号">{{ detail.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="用户ID">{{ detail.userId }}</el-descriptions-item>
            <el-descriptions-item label="渠道ID">{{ detail.channelId || '—' }}</el-descriptions-item>
            <el-descriptions-item label="状态">{{ detail.statusDesc }}</el-descriptions-item>
            <el-descriptions-item label="提款金额">
              {{ formatMoney(detail.amount, detail.currency === 'USDT' ? 'USDT' : 'CNY') }}
            </el-descriptions-item>
            <el-descriptions-item label="手续费">
              {{ formatMoney(detail.fee, detail.currency === 'USDT' ? 'USDT' : 'CNY') }}
            </el-descriptions-item>
            <el-descriptions-item label="实际打款">
              {{ detail.actualAmount != null ? formatMoney(detail.actualAmount, detail.currency === 'USDT' ? 'USDT' : 'CNY') : '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="渠道单号">{{ detail.channelOrderNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="审核备注" :span="2">
              {{ detail.auditRemark || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="银行卡信息" :span="2">
              {{ detail.bankInfo || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="申请时间">{{ formatDateTime(detail.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="打款时间">{{ formatDateTime(detail.paidAt) }}</el-descriptions-item>
          </el-descriptions>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as withdrawApi from '@/api/withdraw'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import {
  FIAT_WITHDRAW_STATUS_OPTIONS,
  buildOrderQueryParams,
  createOrderQuery,
  getFiatWithdrawStatusLabel,
  getFiatWithdrawStatusTagType,
} from '@/constants/orderStatus'
import { useUserStore } from '@/stores/user'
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

async function fetchList() {
  loading.value = true
  try {
    const res = await withdrawApi.listFiatWithdraw(buildOrderQueryParams(query, timeRange.value))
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

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

async function openDetail(orderNo) {
  drawerVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    const res = await withdrawApi.getFiatWithdrawDetail(orderNo)
    detail.value = res.data.data
  } finally {
    detailLoading.value = false
  }
}

async function handleMarkPaid(row) {
  try {
    await ElMessageBox.confirm(`确认订单 ${row.orderNo} 已完成打款？`, '确认打款', { type: 'warning' })
  } catch {
    return
  }
  const res = await withdrawApi.auditWithdraw({
    orderNo: row.orderNo,
    withdrawType: 'FIAT',
    action: 'MARK_PAID',
    remark: '确认打款',
  })
  ElMessage.success(res.data.data?.message || '打款成功')
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
