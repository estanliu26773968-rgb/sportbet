<template>
  <div class="casino-layout">
    <CasinoSubNav />
    <router-view />
  </div>
</template>

<script setup>
import CasinoSubNav from '@/components/casino/CasinoSubNav.vue'
</script>

<style scoped lang="scss">
.casino-layout {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}
</style>
