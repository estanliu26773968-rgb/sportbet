<template>
  <div class="default-layout">
    <HeaderBar />

    <div class="layout-body">
      <aside class="layout-sidebar">
        <SideMenu />
      </aside>

      <main class="layout-main">
        <router-view :key="route.fullPath" />
      </main>
    </div>

    <footer class="layout-footer">
      <p>© {{ year }} SportBet · 请理性投注</p>
    </footer>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRoute } from 'vue-router'
import HeaderBar from '@/components/HeaderBar.vue'
import SideMenu from '@/components/SideMenu.vue'
import { useWalletStore } from '@/stores/wallet'

const route = useRoute()
const year = new Date().getFullYear()
const walletStore = useWalletStore()

onMounted(() => {
  walletStore.fetchBalance()
})
</script>

<style scoped lang="scss">
.default-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--bg-primary);
}

.layout-body {
  display: flex;
  flex: 1;
  min-height: 0;
}

.layout-sidebar {
  flex-shrink: 0;
  width: var(--sidebar-width);
  background: var(--bg-card);
  border-right: 1px solid rgba(255, 255, 255, 0.06);
}

.layout-main {
  flex: 1;
  min-width: 0;
  padding: var(--layout-gap);
  overflow: auto;
}

.layout-footer {
  padding: 12px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  background: var(--bg-card);
  text-align: center;

  p {
    margin: 0;
    font-size: 12px;
    color: var(--text-secondary);
  }
}

@media (max-width: 768px) {
  .layout-sidebar {
    display: none;
  }

  .layout-main {
    padding: 12px;
  }
}
</style>
