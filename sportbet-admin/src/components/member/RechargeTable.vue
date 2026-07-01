<template>
  <div>
    <h4 class="section-title">法币充值</h4>
    <el-table v-loading="loading" :data="fiatRecords" stripe border>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="amount" label="金额" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.amount) }}
        </template>
      </el-table-column>
      <el-table-column prop="channelCode" label="渠道" width="120">
        <template #default="{ row }">{{ row.channelCode || '—' }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
    </el-table>
    <p class="sub-total">法币充值共 {{ fiatTotal }} 条</p>

    <h4 class="section-title">USDT充值</h4>
    <el-table v-loading="loading" :data="cryptoRecords" stripe border>
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="amount" label="金额" min-width="120">
        <template #default="{ row }">
          {{ formatMoney(row.amount, 'USDT') }}
        </template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          {{ row.statusDesc || row.status || '—' }}
        </template>
      </el-table-column>
      <el-table-column prop="extraInfo" label="链/地址" min-width="160">
        <template #default="{ row }">{{ row.extraInfo || '—' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
    </el-table>
    <p class="sub-total">USDT充值共 {{ cryptoTotal }} 条</p>

    <div class="pagination-wrap">
      <el-pagination
        :current-page="pageNum"
        :page-size="pageSize"
        :total="Math.max(fiatTotal, cryptoTotal)"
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
  fiatRecords: { type: Array, default: () => [] },
  cryptoRecords: { type: Array, default: () => [] },
  fiatTotal: { type: Number, default: 0 },
  cryptoTotal: { type: Number, default: 0 },
  pageNum: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 },
})

defineEmits(['page-change'])
</script>

<style scoped lang="scss">
.section-title {
  margin: 16px 0 12px;
  font-size: 14px;
  color: var(--text-secondary);

  &:first-child {
    margin-top: 0;
  }
}

.sub-total {
  margin: 8px 0 0;
  font-size: 12px;
  color: var(--text-secondary);
}
</style>
