<template>
  <section class="profile-card login-history-card">
    <div class="card-header">
      <h2 class="card-title">登录历史</h2>
    </div>

    <el-empty description="登录历史接口尚未开放，暂无法展示记录">
      <template #image>
        <span class="empty-icon">⏱</span>
      </template>
    </el-empty>
  </section>
</template>

<script setup>
</script>

<style scoped lang="scss">
.login-history-card {
  :deep(.el-empty) {
    padding: 24px 0 8px;
  }

  :deep(.el-empty__description) {
    color: var(--text-secondary);
  }
}

.empty-icon {
  font-size: 40px;
  line-height: 1;
  opacity: 0.6;
}
</style>
