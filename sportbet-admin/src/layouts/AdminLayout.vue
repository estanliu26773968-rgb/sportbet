<template>
  <div class="admin-layout">
    <TopHeader />
    <div class="admin-body">
      <Sidebar />
      <MainContent />
    </div>
  </div>
</template>

<script setup>
import TopHeader from '@/components/layout/TopHeader.vue'
import Sidebar from '@/components/layout/Sidebar.vue'
import MainContent from '@/components/layout/MainContent.vue'
</script>

<style scoped lang="scss">
.admin-layout {
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

.admin-body {
  flex: 1;
  display: flex;
  min-height: 0;
}
</style>
