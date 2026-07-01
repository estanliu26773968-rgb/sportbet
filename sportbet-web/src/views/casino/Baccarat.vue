<template>
  <div class="casino-page">
    <header class="page-header">
      <h1 class="page-title">百家乐</h1>
      <p class="page-desc">经典 / 极速 / 旗舰厅 · 多桌模式</p>
    </header>

    <section v-loading="loading" class="page-section">
      <div class="section-header">
        <h2>热门百家乐桌台</h2>
        <span class="section-count">共 {{ tables.length }} 桌</span>
      </div>

      <div v-if="tables.length" class="table-grid">
        <article v-for="table in tables" :key="table.tableId" class="table-card">
          <div class="table-card__header">
            <span class="type-tag">{{ table.tableTypeDesc || '经典' }}</span>
            <span :class="table.status === 1 ? 'status-open' : 'status-closed'">
              {{ table.status === 1 ? '开放' : '维护' }}
            </span>
          </div>
          <h3>{{ table.tableName }}</h3>
          <p class="meta">荷官 {{ table.dealerName || '—' }} · {{ table.onlinePlayers || 0 }} 人在线</p>
          <p class="limits">限红 {{ table.minBet }} - {{ table.maxBet }}</p>
          <el-button type="primary" :disabled="table.status !== 1" @click="enterTable(table)">
            进入桌台
          </el-button>
        </article>
      </div>
      <el-empty v-else-if="!loading" description="暂无百家乐桌台，请确认数据已初始化" />
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as baccaratApi from '@/api/baccarat'
import * as casinoApi from '@/api/casino'

const router = useRouter()
const tables = ref([])
const loading = ref(false)

async function loadTables() {
  loading.value = true
  try {
    const res = await baccaratApi.listTables()
    tables.value = res.data.data || []
    if (!tables.value.length) {
      const fallback = await casinoApi.listTables()
      tables.value = (fallback.data.data || []).filter((t) => t.gameType === 'BACCARAT')
    }
  } catch {
    try {
      const fallback = await casinoApi.listTables()
      tables.value = (fallback.data.data || []).filter((t) => t.gameType === 'BACCARAT')
    } catch {
      tables.value = []
    }
  } finally {
    loading.value = false
  }
}

function enterTable(table) {
  router.push({ name: 'BaccaratPlay', params: { tableId: table.tableId } })
}

onMounted(loadTables)
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';

.table-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.table-card {
  padding: 16px;
  background: var(--bg-card);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: var(--border-radius);
  h3 { margin: 8px 0; }
  .meta, .limits { font-size: 13px; color: var(--text-secondary); margin: 4px 0; }
}

.table-card__header {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
}

.type-tag {
  padding: 2px 8px;
  border-radius: 4px;
  background: rgba(0,231,1,0.12);
  color: var(--color-success);
}

.status-open { color: var(--color-success); }
.status-closed { color: var(--text-secondary); }
</style>
