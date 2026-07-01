<template>
  <aside class="sidebar">
    <el-scrollbar>
      <el-menu
        :default-active="activeMenu"
        router
        class="sidebar-menu"
        background-color="var(--bg-card)"
        text-color="var(--text-secondary)"
        active-text-color="var(--color-success)"
      >
        <template v-for="group in menuGroups" :key="group.title">
          <div class="menu-group-title">{{ group.title }}</div>
          <el-menu-item
            v-for="item in group.items"
            :key="item.path"
            :index="item.path"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
            <el-tag v-if="!item.ready" size="small" type="info" class="dev-tag">待开发</el-tag>
          </el-menu-item>
        </template>
      </el-menu>
    </el-scrollbar>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { MENU_GROUPS, mergeMenus } from '@/constants/menu'
import { usePermissionStore } from '@/stores/permission'

const route = useRoute()
const userStore = useUserStore()
const permissionStore = usePermissionStore()

const menuGroups = computed(() => mergeMenus(
  MENU_GROUPS,
  permissionStore.menus,
  userStore.role,
  permissionStore.permissions,
))

const activeMenu = computed(() => {
  if (route.path.startsWith('/member/')) {
    return '/member'
  }
  return route.path
})
</script>

<style scoped lang="scss">
.sidebar {
  width: var(--sidebar-width);
  flex-shrink: 0;
  background: var(--bg-card);
  border-right: 1px solid var(--bg-hover);
}

.sidebar-menu {
  border-right: none;
  padding: 8px 0 24px;
}

.menu-group-title {
  padding: 12px 20px 6px;
  font-size: 12px;
  color: var(--text-secondary);
  opacity: 0.7;
}

.dev-tag {
  margin-left: auto;
  transform: scale(0.85);
}

:deep(.el-menu-item) {
  height: 44px;
}
</style>
