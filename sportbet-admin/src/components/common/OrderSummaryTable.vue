<template>
  <div>
    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="orderNo" label="订单号" min-width="170" show-overflow-tooltip />
      <el-table-column v-if="showUserId" prop="userId" label="用户ID" width="100" />
      <el-table-column v-if="showBizType" prop="bizType" label="业务类型" width="130" />
      <el-table-column prop="amount" label="金额" min-width="120">
        <template #default="{ row }">
          {{ formatAmount(row) }}
        </template>
      </el-table-column>
      <el-table-column v-if="showWinAmount" prop="winAmount" label="派奖/到账" min-width="120">
        <template #default="{ row }">
          {{ row.winAmount != null ? formatMoney(row.winAmount, currency(row)) : '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          <slot name="status" :row="row">
            {{ row.statusDesc || row.status || '—' }}
          </slot>
        </template>
      </el-table-column>
      <el-table-column v-if="showExtra" prop="extraInfo" label="扩展信息" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ row.extraInfo || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column v-if="$slots.actions" label="操作" :width="actionWidth" fixed="right">
        <template #default="scope">
          <slot name="actions" v-bind="scope" />
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        :current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="$emit('page-change', $event)"
        @size-change="$emit('size-change', $event)"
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
  pageSize: { type: Number, default: 20 },
  showUserId: { type: Boolean, default: true },
  showBizType: { type: Boolean, default: true },
  showWinAmount: { type: Boolean, default: true },
  showExtra: { type: Boolean, default: true },
  actionWidth: { type: Number, default: 160 },
})

defineEmits(['page-change', 'size-change'])

function currency(row) {
  return row.bizType?.includes('USDT') ? 'USDT' : 'CNY'
}

function formatAmount(row) {
  return formatMoney(row.amount, currency(row))
}
</script>

<style scoped lang="scss">
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
