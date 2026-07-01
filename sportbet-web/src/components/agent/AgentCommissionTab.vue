<template>
  <div class="commission-tab">
    <div class="panel-toolbar">
      <el-select
        v-model="filters.status"
        clearable
        placeholder="结算状态"
        size="small"
        @change="handleFilterChange"
      >
        <el-option label="待结算" :value="0" />
        <el-option label="已结算" :value="1" />
      </el-select>
    </div>

    <el-table v-loading="loading" :data="records" stripe empty-text="暂无佣金记录">
      <el-table-column prop="commissionAmount" label="佣金金额" min-width="110" align="right">
        <template #default="{ row }">{{ formatMoney(row.commissionAmount) }}</template>
      </el-table-column>
      <el-table-column prop="userId" label="来源用户" width="100" align="center" />
      <el-table-column prop="sourceOrderNo" label="关联订单" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          <router-link
            v-if="row.sourceOrderNo"
            class="order-link"
            :to="{ path: '/orders', query: { tab: 'sports' } }"
          >
            {{ row.sourceOrderNo }}
          </router-link>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column prop="betAmount" label="投注额" min-width="100" align="right">
        <template #default="{ row }">{{ formatMoney(row.betAmount) }}</template>
      </el-table-column>
      <el-table-column prop="commissionRate" label="比例" width="80" align="right">
        <template #default="{ row }">
          {{ row.commissionRate != null ? `${Number(row.commissionRate)}%` : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="160">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="commissionTagType(row.status)" size="small" effect="dark">
            {{ row.statusDesc || commissionStatusLabel(row.status) }}
          </el-tag>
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
        @current-change="loadCommissions"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import dayjs from 'dayjs'
import * as agentApi from '@/api/agent'
import { formatMoney } from '@/utils/format'

const records = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const filters = reactive({
  status: null,
})

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}

function commissionStatusLabel(status) {
  if (status === 0) return '待结算'
  if (status === 1) return '已结算'
  return '—'
}

function commissionTagType(status) {
  if (status === 1) return 'success'
  if (status === 0) return 'warning'
  return 'info'
}

function handleFilterChange() {
  pageNum.value = 1
  loadCommissions()
}

function handleSizeChange() {
  pageNum.value = 1
  loadCommissions()
}

async function loadCommissions() {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    }
    if (filters.status !== null && filters.status !== '') {
      params.status = filters.status
    }
    const response = await agentApi.getCommissionList(params)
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

onMounted(loadCommissions)

defineExpose({ reload: loadCommissions })
</script>

<style scoped lang="scss">
.commission-tab {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.panel-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.order-link {
  color: var(--color-success);
  text-decoration: none;

  &:hover {
    text-decoration: underline;
  }
}

.table-pagination {
  display: flex;
  justify-content: flex-end;
}
</style>
