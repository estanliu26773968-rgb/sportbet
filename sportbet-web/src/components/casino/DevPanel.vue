<template>
  <section class="dev-panel">
    <div class="dev-panel__icon">🚧</div>
    <h3 class="dev-panel__title">{{ title }}</h3>
    <p class="dev-panel__desc">{{ description }}</p>
  </section>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: '功能开发中',
  },
  description: {
    type: String,
    default: '该功能尚未开放 API，敬请期待。',
  },
})
</script>

<style scoped lang="scss">
.dev-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 160px;
  padding: 24px;
  border: 1px dashed rgba(255, 255, 255, 0.12);
  border-radius: calc(var(--border-radius) + 2px);
  background: rgba(255, 255, 255, 0.02);
  text-align: center;
}

.dev-panel__icon {
  font-size: 28px;
}

.dev-panel__title {
  margin: 0;
  font-size: 16px;
  color: var(--text-primary);
}

.dev-panel__desc {
  margin: 0;
  max-width: 420px;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.6;
}
</style>
