<template>
  <el-empty :description="`${title} — 接口开发中`">
    <template #image>
      <el-icon :size="48" color="var(--text-secondary)"><Tools /></el-icon>
    </template>
    <p class="hint">{{ hint }}</p>
  </el-empty>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  hint: {
    type: String,
    default: '该功能后端接口尚未开放，页面将在接口就绪后接入真实数据。',
  },
})
</script>

<style scoped lang="scss">
.hint {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--text-secondary);
}
</style>
