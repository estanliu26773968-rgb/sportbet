<template>
  <header class="top-header">
    <div class="header-left">
      <span class="logo">SportBet</span>
      <span class="subtitle">运营后台</span>
    </div>
    <div class="header-right">
      <el-tag size="small" type="success">{{ roleLabel }}</el-tag>
      <span class="username">{{ userStore.username }}</span>
      <el-button text type="danger" @click="handleLogout">退出</el-button>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getRoleLabel } from '@/utils/permission'

const router = useRouter()
const userStore = useUserStore()

const roleLabel = computed(() => getRoleLabel(userStore.role))

async function handleLogout() {
  await ElMessageBox.confirm('确定退出登录？', '提示', { type: 'warning' })
  await userStore.logout()
  router.push('/login')
}
</script>

<style scoped lang="scss">
.top-header {
  height: var(--header-height);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background: var(--bg-card);
  border-bottom: 1px solid var(--bg-hover);
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: baseline;
  gap: 10px;

  .logo {
    font-size: 18px;
    font-weight: 700;
    color: var(--color-success);
  }

  .subtitle {
    font-size: 13px;
    color: var(--text-secondary);
  }
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;

  .username {
    color: var(--text-secondary);
    font-size: 14px;
  }
}
</style>
