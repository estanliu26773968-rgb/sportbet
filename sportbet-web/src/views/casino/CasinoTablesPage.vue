<template>
  <div class="casino-page">
    <header class="page-header">
      <h1 class="page-title">{{ title }}</h1>
      <p class="page-desc">{{ description }}</p>
    </header>

    <section v-if="showFilters" class="filter-bar">
      <button
        type="button"
        class="filter-chip"
        :class="{ 'is-active': activeFilter === 'ALL' }"
        @click="activeFilter = 'ALL'"
      >
        全部
      </button>
      <button
        v-for="item in LIVE_GAME_FILTERS"
        :key="item.code"
        type="button"
        class="filter-chip"
        :class="{ 'is-active': activeFilter === item.code }"
        @click="activeFilter = item.code"
      >
        {{ item.label }}
      </button>
    </section>

    <section v-loading="loading" class="page-section">
      <div class="section-header">
        <h2>{{ sectionTitle }}</h2>
        <span class="section-count">共 {{ displayTables.length }} 桌</span>
      </div>

      <div v-if="displayTables.length" class="table-grid">
        <CasinoTableCard
          v-for="table in displayTables"
          :key="table.tableId"
          :table="table"
          :show-roadmap="showRoadmap"
          :entering="enteringId === table.tableId"
          @enter="handleEnterTable"
        />
      </div>
      <el-empty v-else-if="!loading" :description="emptyText" />
    </section>

    <CasinoSessionDialog v-model="sessionVisible" :table="activeTable" :session="activeSession" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as casinoApi from '@/api/casino'
import CasinoSessionDialog from '@/components/casino/CasinoSessionDialog.vue'
import CasinoTableCard from '@/components/casino/CasinoTableCard.vue'
import { LIVE_GAME_FILTERS, getPlayRoute } from '@/constants/casino'
import { useCasinoTables } from '@/composables/useCasinoTables'

const router = useRouter()

const props = defineProps({
  title: {
    type: String,
    required: true,
  },
  description: {
    type: String,
    default: '',
  },
  gameTypes: {
    type: Array,
    default: () => [],
  },
  showFilters: {
    type: Boolean,
    default: false,
  },
  showRoadmap: {
    type: Boolean,
    default: false,
  },
  sectionTitle: {
    type: String,
    default: '桌台列表',
  },
  emptyText: {
    type: String,
    default: '暂无桌台数据',
  },
})

const { tables, loading, fetchTables, filterByGameType } = useCasinoTables()
const activeFilter = ref('ALL')
const sessionVisible = ref(false)
const activeTable = ref(null)
const activeSession = ref(null)
const enteringId = ref(null)

const displayTables = computed(() => {
  if (props.showFilters) {
    if (activeFilter.value === 'ALL') {
      return tables.value
    }
    return filterByGameType(activeFilter.value)
  }
  if (props.gameTypes.length) {
    return filterByGameType(props.gameTypes)
  }
  return tables.value
})

async function handleEnterTable(table) {
  const playRoute = getPlayRoute(table)
  if (playRoute) {
    router.push(playRoute)
    return
  }

  enteringId.value = table.tableId
  try {
    const response = await casinoApi.getSession(table.tableId)
    activeTable.value = table
    activeSession.value = response.data.data
    sessionVisible.value = true
    ElMessage.success('已进入桌台')
  } finally {
    enteringId.value = null
  }
}

onMounted(fetchTables)
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';
</style>
