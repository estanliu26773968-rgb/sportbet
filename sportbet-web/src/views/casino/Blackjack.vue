<template>
  <div class="casino-page">
    <header class="page-header">
      <h1 class="page-title">21点</h1>
      <p class="page-desc">二十一点桌台 · 限红与在线人数</p>
    </header>

    <section v-loading="loading" class="page-section">
      <div class="section-header">
        <h2>21点桌台</h2>
        <span class="section-count">共 {{ tables.length }} 桌</span>
      </div>

      <div v-if="tables.length" class="table-grid">
        <CasinoTableCard
          v-for="table in tables"
          :key="table.tableId"
          :table="table"
          @enter="enterTable"
        />
      </div>
      <el-empty v-else-if="!loading" description="暂无21点桌台数据" />
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as casinoApi from '@/api/casino'
import CasinoTableCard from '@/components/casino/CasinoTableCard.vue'

const router = useRouter()
const tables = ref([])
const loading = ref(false)

async function loadTables() {
  loading.value = true
  try {
    const res = await casinoApi.listTables()
    tables.value = (res.data.data || []).filter((t) => t.gameType === 'BLACKJACK')
  } finally {
    loading.value = false
  }
}

function enterTable(table) {
  router.push({ name: 'BlackjackPlay', params: { tableId: table.tableId } })
}

onMounted(loadTables)
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';
</style>
