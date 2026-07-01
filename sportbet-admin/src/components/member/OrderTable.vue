<template>
  <div>
    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="bizType" label="业务类型" width="130" />
      <el-table-column prop="amount" label="金额" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.amount) }}
        </template>
      </el-table-column>
      <el-table-column prop="winAmount" label="派奖/到账" min-width="120">
        <template #default="{ row }">
          {{ row.winAmount != null ? formatMoney(row.winAmount) : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          {{ row.statusDesc || row.status || '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="extraInfo" label="备注" min-width="140">
        <template #default="{ row }">{{ row.extraInfo || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        :current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="$emit('page-change', $event)"
      />
    </div>
  </div>
</template>

<script setup>
import { formatDateTime, formatMoney } from '@/utils/format'

defineProps({
  loading: { type: Boolean, default: false },
  records: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  pageNum: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 },
})

defineEmits(['page-change'])
</script>
