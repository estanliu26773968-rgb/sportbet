<template>
  <nav class="casino-sub-nav">
    <button
      type="button"
      class="casino-sub-nav__toggle"
      @click="collapsed = !collapsed"
    >
      <span>娱乐场菜单</span>
      <span class="casino-sub-nav__chevron" :class="{ 'is-collapsed': collapsed }">▾</span>
    </button>

    <div v-show="!collapsed" class="casino-sub-nav__list">
      <router-link
        v-for="item in CASINO_SUB_NAV"
        :key="item.path"
        :to="item.path"
        class="casino-sub-nav__item"
      >
        <span class="casino-sub-nav__icon">{{ item.icon }}</span>
        <span>{{ item.label }}</span>
      </router-link>
    </div>
  </nav>
</template>

<script setup>
import { ref } from 'vue'
import { CASINO_SUB_NAV } from '@/constants/casino'

const collapsed = ref(false)
</script>

<style scoped lang="scss">
.casino-sub-nav {
  margin-bottom: 16px;
  padding: 12px;
  background: color-mix(in srgb, var(--bg-card) 92%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 2px);
}

.casino-sub-nav__toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 4px 2px 10px;
  border: none;
  background: transparent;
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.casino-sub-nav__chevron {
  transition: transform 0.2s;

  &.is-collapsed {
    transform: rotate(-90deg);
  }
}

.casino-sub-nav__list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.casino-sub-nav__item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  border-radius: 999px;
  background: var(--bg-elevated);
  color: var(--text-secondary);
  font-size: 13px;
  text-decoration: none;
  transition: color 0.2s, background 0.2s, box-shadow 0.2s;

  &:hover {
    color: var(--text-primary);
    background: var(--bg-hover);
  }

  &.router-link-active {
    color: var(--text-primary);
    background: rgba(0, 231, 1, 0.12);
    box-shadow: inset 0 0 0 1px rgba(0, 231, 1, 0.35);
  }
}

.casino-sub-nav__icon {
  font-size: 14px;
}
</style>
