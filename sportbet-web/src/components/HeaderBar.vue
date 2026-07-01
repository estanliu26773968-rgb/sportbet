<template>
  <header class="header-bar">
    <div class="header-left">
      <router-link class="brand" to="/">SportBet</router-link>
      <nav class="header-nav">
        <router-link
          v-for="item in navItems"
          :key="item.path"
          class="nav-link"
          :to="item.path"
        >
          {{ item.label }}
        </router-link>
      </nav>
    </div>

    <div class="header-right">
      <WalletCard
        :balance="walletStore.availableBalance"
        :currency="walletStore.currency"
      />
      <router-link class="profile-link" to="/profile">
        <span class="profile-avatar">
          <StaticImage
            v-if="userStore.userInfo?.avatarUrl"
            :src="userStore.userInfo.avatarUrl"
            fallback="avatar"
            alt=""
            class="profile-avatar-img"
          />
          <template v-else>{{ avatarText }}</template>
        </span>
        <span class="profile-name">{{ displayName }}</span>
      </router-link>
      <el-button class="logout-btn" plain size="small" @click="handleLogout">
        退出
      </el-button>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import WalletCard from '@/components/WalletCard.vue'
import StaticImage from '@/components/StaticImage.vue'
import { useUserStore } from '@/stores/user'
import { useWalletStore } from '@/stores/wallet'

const router = useRouter()
const userStore = useUserStore()
const walletStore = useWalletStore()

const navItems = [
  { label: '体育', path: '/sports' },
  { label: '娱乐场', path: '/casino' },
  { label: '钱包', path: '/wallet' },
]

const avatarText = computed(() => {
  const name = userStore.userInfo?.nickname || userStore.username || '?'
  return name.charAt(0).toUpperCase()
})

const displayName = computed(() => {
  return userStore.userInfo?.nickname || userStore.username || '用户'
})

async function handleLogout() {
  await userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped lang="scss">
.header-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: var(--header-height);
  padding: 0 20px;
  background: var(--bg-card);
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.brand {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-success);
  text-decoration: none;
  white-space: nowrap;

  &:hover {
    opacity: 0.9;
  }
}

.header-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-left: 8px;
}

.nav-link {
  padding: 8px 12px;
  border-radius: var(--border-radius);
  font-size: 14px;
  color: var(--text-secondary);
  text-decoration: none;
  transition: color 0.2s, background 0.2s;

  &:hover {
    color: var(--text-primary);
    background: var(--bg-hover);
  }

  &.router-link-active {
    color: var(--text-primary);
    background: var(--bg-elevated);
  }
}

.profile-link {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  border-radius: var(--border-radius);
  text-decoration: none;
  transition: background 0.2s;

  &:hover {
    background: var(--bg-hover);
  }

  &.router-link-active .profile-name {
    color: var(--color-success);
  }
}

.profile-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--bg-elevated);
  font-size: 13px;
  font-weight: 600;
  color: var(--color-success);
  overflow: hidden;
}

.profile-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  color: var(--text-primary);
}

.logout-btn {
  --el-button-text-color: var(--text-secondary);
  --el-button-border-color: rgba(255, 255, 255, 0.12);
  --el-button-hover-text-color: var(--text-primary);
  --el-button-hover-border-color: rgba(255, 255, 255, 0.2);
  --el-button-hover-bg-color: var(--bg-hover);
}

@media (max-width: 768px) {
  .header-nav,
  .profile-name {
    display: none;
  }

  .header-bar {
    padding: 0 12px;
  }
}
</style>
