<template>
  <div class="profile-page">
    <header class="page-header">
      <div class="header-row">
        <div>
          <h1 class="page-title">个人中心</h1>
          <p class="page-desc">管理账户资料、安全设置与登录信息</p>
        </div>
        <el-button type="primary" plain @click="$router.push('/profile/report')">
          个人报表
        </el-button>
      </div>
    </header>

    <div class="profile-grid">
      <UserCard
        :profile="profile"
        :user-info="userInfo"
        :loading="loading"
      />
      <SecurityCard
        :profile="profile"
        :user-info="userInfo"
        :loading="loading"
      />
      <LoginHistoryCard />
      <AccountActionCard :on-refresh="loadProfile" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import AccountActionCard from '@/components/profile/AccountActionCard.vue'
import LoginHistoryCard from '@/components/profile/LoginHistoryCard.vue'
import SecurityCard from '@/components/profile/SecurityCard.vue'
import UserCard from '@/components/profile/UserCard.vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const loading = computed(() => userStore.profileLoading)
const profile = computed(() => userStore.profile)
const userInfo = computed(() => userStore.userInfo)

async function loadProfile() {
  await userStore.fetchUserCenter()
}

onMounted(() => {
  loadProfile()
})
</script>

<style scoped lang="scss">
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  padding: 4px 0;
}

.header-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.page-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.profile-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

@media (max-width: 1024px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
</style>

<style lang="scss">
.profile-card {
  padding: 16px 20px 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);

  .card-header {
    margin-bottom: 16px;
  }

  .card-title {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
    color: var(--text-primary);
  }
}
</style>
