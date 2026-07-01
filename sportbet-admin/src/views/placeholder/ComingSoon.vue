<template>
  <div class="page-card dev-placeholder">
    <el-empty :description="`${moduleName} — 接口开发中`">
      <template #image>
        <el-icon :size="64" color="var(--text-secondary)"><Tools /></el-icon>
      </template>
      <p class="hint">该模块后端接口尚未开放，页面将在接口就绪后接入真实数据。</p>
    </el-empty>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const moduleName = computed(() => route.meta.module || route.meta.title || '功能')
</script>

<style scoped lang="scss">
.hint {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--text-secondary);
}
</style>
