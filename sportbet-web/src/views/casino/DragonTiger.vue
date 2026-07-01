<template>
  <div class="casino-page">
    <header class="page-header">
      <h1 class="page-title">龙虎</h1>
      <p class="page-desc">经典龙虎斗桌台</p>
    </header>

    <section v-loading="loading" class="page-section">
      <div class="section-header">
        <h2>龙虎桌台</h2>
        <span class="section-count">共 {{ dtTables.length }} 桌</span>
      </div>

      <div v-if="dtTables.length" class="table-grid">
        <CasinoTableCard
          v-for="table in dtTables"
          :key="table.tableId"
          :table="table"
          @enter="enterTable"
        />
      </div>
      <el-empty v-else-if="!loading" description="暂无龙虎桌台数据" />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import CasinoTableCard from '@/components/casino/CasinoTableCard.vue'
import { useCasinoTables } from '@/composables/useCasinoTables'

const router = useRouter()
const { loading, fetchTables, filterByGameType } = useCasinoTables()

const dtTables = computed(() => filterByGameType('DRAGON_TIGER'))

function enterTable(table) {
  router.push({ name: 'DragonTigerPlay', params: { tableId: table.tableId } })
}

onMounted(fetchTables)
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';
</style>
