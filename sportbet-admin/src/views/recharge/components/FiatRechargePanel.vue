<template>
  <div>
    <OrderQueryBar
      v-model:time-range="timeRange"
      :query="query"
      :loading="loading"
      :status-options="RECHARGE_STATUS_OPTIONS"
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
      <el-table-column prop="amount" label="充值金额" min-width="120">
        <template #default="{ row }">{{ formatMoney(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="actualAmount" label="实际到账" min-width="120">
        <template #default="{ row }">
          {{ row.actualAmount != null ? formatMoney(row.actualAmount) : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getRechargeStatusTagType(row.status)" size="small">
            {{ getRechargeStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="paidAt" label="支付时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.paidAt) }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.orderNo)">详情</el-button>
          <el-button
            v-if="userStore.canWrite"
            link
            type="warning"
            @click="handleResend(row.orderNo)"
          >
            重发回调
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

    <el-drawer v-model="drawerVisible" title="充值订单详情" size="560px" destroy-on-close>
      <div v-loading="detailLoading">
        <template v-if="detail">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单号">{{ detail.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="用户ID">{{ detail.userId }}</el-descriptions-item>
            <el-descriptions-item label="充值金额">{{ formatMoney(detail.amount) }}</el-descriptions-item>
            <el-descriptions-item label="实际到账">
              {{ detail.actualAmount != null ? formatMoney(detail.actualAmount) : '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="状态">{{ detail.statusDesc || detail.status }}</el-descriptions-item>
            <el-descriptions-item label="支付时间">{{ formatDateTime(detail.paidAt) }}</el-descriptions-item>
          </el-descriptions>

          <h4 class="sub-title">回调日志</h4>
          <el-table :data="detail.callbackLogs || []" stripe border size="small">
            <el-table-column prop="callbackId" label="回调ID" min-width="120" show-overflow-tooltip />
            <el-table-column prop="signValid" label="签名校验" width="90">
              <template #default="{ row }">{{ row.signValid === 1 ? '通过' : '失败' }}</template>
            </el-table-column>
            <el-table-column prop="processStatus" label="处理状态" width="90" />
            <el-table-column prop="parsedAmount" label="解析金额" min-width="100">
              <template #default="{ row }">
                {{ row.parsedAmount != null ? formatMoney(row.parsedAmount) : '—' }}
              </template>
            </el-table-column>
            <el-table-column prop="errorMsg" label="错误信息" min-width="120" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="时间" min-width="160">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!detail.callbackLogs?.length" description="暂无回调日志" />
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as paymentApi from '@/api/payment'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import { useUserStore } from '@/stores/user'
import {
  RECHARGE_STATUS_OPTIONS,
  buildOrderQueryParams,
  createOrderQuery,
  getRechargeStatusLabel,
  getRechargeStatusTagType,
} from '@/constants/orderStatus'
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
    const res = await paymentApi.listRechargeOrders(buildOrderQueryParams(query, timeRange.value))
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
    const res = await paymentApi.getPaymentDetail(orderNo)
    detail.value = res.data.data
  } finally {
    detailLoading.value = false
  }
}

async function handleResend(orderNo) {
  await ElMessageBox.confirm(`确定重发订单 ${orderNo} 的支付回调？`, '重发回调', { type: 'warning' })
  await paymentApi.resendPaymentCallback(orderNo)
  ElMessage.success('回调已重发')
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.sub-title {
  margin: 16px 0 12px;
  font-size: 14px;
  color: var(--text-secondary);
}
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
