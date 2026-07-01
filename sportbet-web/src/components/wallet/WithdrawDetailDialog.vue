<template>
  <el-dialog
    :model-value="visible"
    title="提款详情"
    width="480px"
    align-center
    @update:model-value="$emit('update:visible', $event)"
  >
    <dl v-if="record" class="detail-list">
      <div class="detail-row">
        <dt>提款单号</dt>
        <dd>{{ record.withdrawNo || '—' }}</dd>
      </div>
      <div class="detail-row">
        <dt>链类型</dt>
        <dd>{{ record.chainType || '—' }}</dd>
      </div>
      <div class="detail-row">
        <dt>目标地址</dt>
        <dd>{{ record.toAddress || '—' }}</dd>
      </div>
      <div class="detail-row">
        <dt>提款金额</dt>
        <dd>{{ formatMoney(record.amount) }}</dd>
      </div>
      <div class="detail-row">
        <dt>手续费</dt>
        <dd>{{ formatMoney(record.fee) }}</dd>
      </div>
      <div class="detail-row">
        <dt>实际到账</dt>
        <dd>{{ formatMoney(record.actualAmount) }}</dd>
      </div>
      <div class="detail-row">
        <dt>状态</dt>
        <dd>
          <el-tag :type="statusMeta.tagType" size="small" effect="dark">
            {{ statusMeta.label }}
          </el-tag>
        </dd>
      </div>
      <div v-if="record.txHash" class="detail-row">
        <dt>交易哈希</dt>
        <dd>{{ record.txHash }}</dd>
      </div>
      <div v-if="record.failReason" class="detail-row">
        <dt>失败原因</dt>
        <dd>{{ record.failReason }}</dd>
      </div>
      <div class="detail-row">
        <dt>创建时间</dt>
        <dd>{{ formatTime(record.createdAt) }}</dd>
      </div>
    </dl>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'
import dayjs from 'dayjs'
import { formatMoney } from '@/utils/format'
import { getWithdrawStatusMeta } from '@/utils/withdrawLabels'

const props = defineProps({
  visible: { type: Boolean, default: false },
  record: { type: Object, default: null },
})

defineEmits(['update:visible'])

const statusMeta = computed(() => (
  getWithdrawStatusMeta(props.record?.status, props.record?.statusDesc)
))

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}
</script>

<style scoped lang="scss">
.detail-list {
  margin: 0;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);

  &:last-child {
    border-bottom: none;
  }

  dt {
    margin: 0;
    flex-shrink: 0;
    font-size: 13px;
    color: var(--text-secondary);
  }

  dd {
    margin: 0;
    font-size: 14px;
    color: var(--text-primary);
    text-align: right;
    word-break: break-all;
  }
}
</style>
