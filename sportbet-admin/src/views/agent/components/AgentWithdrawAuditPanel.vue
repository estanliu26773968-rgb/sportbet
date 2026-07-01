<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="用户ID">
        <el-input
          v-model="query.userId"
          placeholder="代理用户ID"
          clearable
          style="width: 140px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="订单号">
        <el-input
          v-model="query.orderNo"
          placeholder="订单号"
          clearable
          style="width: 180px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="审核状态">
        <el-select v-model="query.auditStatus" style="width: 140px">
          <el-option label="待审核" :value="0" />
          <el-option label="待打款" :value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-alert
      v-if="!userStore.canWrite"
      type="info"
      :closable="false"
      show-icon
      title="当前角色仅可查看，审核操作需 ADMIN 或 OPERATOR 权限。"
      class="info-alert"
    />

    <div class="table-toolbar">
      <span class="total-text">共 {{ records.length }} 条（仅一级/二级代理）</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="agentCode" label="代理编码" min-width="110" />
      <el-table-column prop="agentLevelDesc" label="代理层级" width="100" />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="withdrawType" label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="row.withdrawType === 'USDT' ? 'warning' : 'primary'" size="small">
            {{ row.withdrawType === 'USDT' ? 'USDT' : '法币' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderNo" label="订单号" min-width="170" show-overflow-tooltip />
      <el-table-column prop="amount" label="提款金额" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.amount, row.withdrawType === 'USDT' ? 'USDT' : (row.currency || 'CNY')) }}
        </template>
      </el-table-column>
      <el-table-column prop="fee" label="手续费" min-width="110">
        <template #default="{ row }">
          {{ formatMoney(row.fee, row.withdrawType === 'USDT' ? 'USDT' : (row.currency || 'CNY')) }}
        </template>
      </el-table-column>
      <el-table-column label="收款信息" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.withdrawType === 'USDT'">
            {{ row.chainType || '—' }} · {{ row.toAddress || '—' }}
          </span>
          <span v-else>{{ row.currency || 'CNY' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          <el-tag
            :type="row.withdrawType === 'USDT'
              ? getCryptoWithdrawStatusTagType(row.status)
              : getFiatWithdrawStatusTagType(row.status)"
            size="small"
          >
            {{ row.statusDesc }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="申请时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <template v-if="userStore.canWrite">
            <template v-if="row.status === 0">
              <el-button link type="success" @click="handleAudit(row, 'APPROVE')">通过</el-button>
              <el-button link type="danger" @click="openReject(row)">拒绝</el-button>
            </template>
            <el-button
              v-else-if="row.status === 1"
              link
              type="primary"
              @click="handleAudit(row, 'MARK_PAID')"
            >
              确认打款
            </el-button>
          </template>
          <span v-else class="readonly-hint">只读</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="rejectDialogVisible" title="拒绝代理提现" width="480px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="订单号">
          <span>{{ rejectRow?.orderNo }}</span>
        </el-form-item>
        <el-form-item label="拒绝原因" required>
          <el-input
            v-model="rejectRemark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请填写拒绝原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="confirmReject">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as agentApi from '@/api/agent'
import * as withdrawApi from '@/api/withdraw'
import {
  getCryptoWithdrawStatusTagType,
  getFiatWithdrawStatusTagType,
} from '@/constants/orderStatus'
import { useUserStore } from '@/stores/user'
import { formatDateTime, formatMoney } from '@/utils/format'

const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const records = ref([])

const query = reactive({
  userId: '',
  orderNo: '',
  auditStatus: 0,
})

const rejectDialogVisible = ref(false)
const rejectRow = ref(null)
const rejectRemark = ref('')

function buildParams() {
  const params = { status: query.auditStatus }
  if (query.userId) {
    params.userId = Number(query.userId)
  }
  if (query.orderNo) {
    params.orderNo = query.orderNo.trim()
  }
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await agentApi.listAgentWithdrawAudits(buildParams())
    records.value = res.data.data ?? []
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  fetchList()
}

function handleReset() {
  query.userId = ''
  query.orderNo = ''
  query.auditStatus = 0
  fetchList()
}

async function handleAudit(row, action) {
  if (!userStore.canWrite) {
    return
  }
  const actionLabel = action === 'APPROVE' ? '审核通过' : '确认打款'
  try {
    await ElMessageBox.confirm(`确认对订单 ${row.orderNo} 执行${actionLabel}？`, '审核确认', {
      type: 'warning',
    })
  } catch {
    return
  }
  submitting.value = true
  try {
    const res = await withdrawApi.auditWithdraw({
      orderNo: row.orderNo,
      withdrawType: row.withdrawType,
      action,
      remark: action === 'APPROVE' ? '代理提现审核通过' : '确认打款',
    })
    ElMessage.success(res.data.data?.message || '操作成功')
    fetchList()
  } finally {
    submitting.value = false
  }
}

function openReject(row) {
  rejectRow.value = row
  rejectRemark.value = ''
  rejectDialogVisible.value = true
}

async function confirmReject() {
  if (!rejectRemark.value.trim()) {
    ElMessage.warning('请填写拒绝原因')
    return
  }
  submitting.value = true
  try {
    const res = await withdrawApi.auditWithdraw({
      orderNo: rejectRow.value.orderNo,
      withdrawType: rejectRow.value.withdrawType,
      action: 'REJECT',
      remark: rejectRemark.value.trim(),
    })
    ElMessage.success(res.data.data?.message || '已拒绝')
    rejectDialogVisible.value = false
    fetchList()
  } finally {
    submitting.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
.readonly-hint {
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
