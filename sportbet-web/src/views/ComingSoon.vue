<template>
  <div class="coming-soon">
    <h2>{{ title }}</h2>
    <p>模块开发中，敬请期待</p>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const title = computed(() => route.meta.title || '页面')
</script>

<style scoped lang="scss">
.coming-soon {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 320px;
  padding: 32px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

h2 {
  margin: 0 0 8px;
  font-size: 22px;
  color: var(--text-primary);
}

p {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}
</style>
