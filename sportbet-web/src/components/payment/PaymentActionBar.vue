<template>
  <div class="payment-action-bar">
    <el-button
      type="primary"
      class="action-success"
      :loading="processing"
      :disabled="disabled"
      @click="$emit('success')"
    >
      模拟支付成功
    </el-button>
    <el-button
      type="danger"
      plain
      :loading="processing"
      :disabled="disabled"
      @click="$emit('fail')"
    >
      模拟支付失败
    </el-button>
    <el-button
      plain
      :disabled="processing"
      @click="$emit('cancel')"
    >
      取消支付
    </el-button>
  </div>
</template>

<script setup>
defineProps({
  processing: { type: Boolean, default: false },
  disabled: { type: Boolean, default: false },
})

defineEmits(['success', 'fail', 'cancel'])
</script>

<style scoped lang="scss">
.payment-action-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.action-success {
  --el-button-bg-color: var(--color-success);
  --el-button-border-color: var(--color-success);
  --el-button-hover-bg-color: #1fff20;
  --el-button-hover-border-color: #1fff20;
}
</style>
