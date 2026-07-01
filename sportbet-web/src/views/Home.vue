<template>
  <div class="home-page">
    <section class="welcome-bar">
      <div>
        <h1 class="welcome-title">欢迎回来，{{ userStore.username || '玩家' }}</h1>
        <p class="welcome-desc">探索热门赛事与真人娱乐场，开启今日竞猜之旅</p>
      </div>
    </section>

    <HomeBanner />

    <QuickEntry />

    <section class="home-section">
      <div class="section-header">
        <h2 class="section-title">热门赛事</h2>
        <router-link class="section-more" to="/sports">查看全部 →</router-link>
      </div>

      <div v-loading="matchesLoading" class="card-grid">
        <template v-if="matches.length">
          <MatchCard
            v-for="match in matches"
            :key="match.matchId"
            :match="match"
          />
        </template>
        <el-empty v-else-if="!matchesLoading" description="暂无赛事数据" />
      </div>
    </section>

    <section class="home-section">
      <div class="section-header">
        <h2 class="section-title">真人娱乐场</h2>
        <router-link class="section-more" to="/casino/live">查看全部 →</router-link>
      </div>

      <div v-loading="tablesLoading" class="card-grid">
        <template v-if="tables.length">
          <GameCard
            v-for="table in tables"
            :key="table.tableId"
            :table="table"
          />
        </template>
        <el-empty v-else-if="!tablesLoading" description="暂无桌台数据" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import * as casinoApi from '@/api/casino'
import * as sportsbookApi from '@/api/sportsbook'
import GameCard from '@/components/GameCard.vue'
import HomeBanner from '@/components/home/HomeBanner.vue'
import QuickEntry from '@/components/home/QuickEntry.vue'
import MatchCard from '@/components/MatchCard.vue'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const matches = ref([])
const tables = ref([])
const matchesLoading = ref(false)
const tablesLoading = ref(false)

const PREVIEW_SIZE = 4

async function loadMatches() {
  matchesLoading.value = true
  try {
    const response = await sportsbookApi.listMatches({
      pageNum: 1,
      pageSize: PREVIEW_SIZE,
    })
    matches.value = response.data.data?.records ?? []
  } catch {
    matches.value = []
  } finally {
    matchesLoading.value = false
  }
}

async function loadTables() {
  tablesLoading.value = true
  try {
    const response = await casinoApi.listTables()
    const list = response.data.data ?? []
    tables.value = list.slice(0, PREVIEW_SIZE)
  } catch {
    tables.value = []
  } finally {
    tablesLoading.value = false
  }
}

onMounted(() => {
  loadMatches()
  loadTables()
})
</script>

<style scoped lang="scss">
.home-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.welcome-bar {
  padding: 4px 0 8px;
}

.welcome-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.welcome-desc {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.home-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
}

.section-more {
  font-size: 13px;
  color: var(--color-success);
  text-decoration: none;

  &:hover {
    text-decoration: underline;
  }
}

.card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
  min-height: 80px;
}
</style>
