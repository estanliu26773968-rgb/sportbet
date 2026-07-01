<template>
  <aside class="match-list-panel">
    <div class="panel-filters">
      <el-select v-model="filters.sportType" size="small" clearable placeholder="体育类型" @change="handleFilterChange">
        <el-option label="足球" value="FOOTBALL" />
        <el-option label="篮球" value="BASKETBALL" />
      </el-select>
      <el-select v-model="filters.matchStatus" size="small" clearable placeholder="赛事状态" @change="handleFilterChange">
        <el-option label="未开始" value="NOT_STARTED" />
        <el-option label="进行中" value="LIVE" />
        <el-option label="已结束" value="FINISHED" />
      </el-select>
    </div>

    <div v-loading="loading" class="match-list">
      <SportsMatchItem
        v-for="match in displayMatches"
        :key="match.matchId"
        :match="match"
        :active="match.matchId === selectedMatchId"
        @select="(item) => $emit('select', item)"
      />
      <el-empty v-if="!loading && !displayMatches.length" :description="loadError || '暂无赛事'" />
    </div>

    <div class="list-pagination">
      <el-pagination
        v-model:current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        small
        background
        @current-change="loadMatches"
      />
    </div>
  </aside>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import * as sportsbookApi from '@/api/sportsbook'
import SportsMatchItem from '@/components/sports/SportsMatchItem.vue'

const props = defineProps({
  selectedMatchId: {
    type: [Number, String],
    default: null,
  },
  matches: {
    type: Array,
    default: null,
  },
})

const displayMatches = computed(() => {
  return props.matches ?? internalMatches.value
})

const emit = defineEmits(['select', 'loaded'])

const internalMatches = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const loadError = ref('')

const filters = reactive({
  sportType: '',
  matchStatus: '',
})

function handleFilterChange() {
  pageNum.value = 1
  loadMatches()
}

async function loadMatches() {
  loading.value = true
  loadError.value = ''
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
    }
    if (filters.sportType) {
      params.sportType = filters.sportType
    }
    if (filters.matchStatus) {
      params.matchStatus = filters.matchStatus
    }
    const response = await sportsbookApi.listMatches(params)
    const data = response.data.data
    internalMatches.value = data?.records ?? []
    total.value = data?.total ?? 0
    emit('loaded', internalMatches.value)
  } catch {
    internalMatches.value = []
    total.value = 0
    loadError.value = '无法加载赛事，请确认后端 :8080 已启动'
  } finally {
    loading.value = false
  }
}

onMounted(loadMatches)

defineExpose({ reload: loadMatches })
</script>

<style scoped lang="scss">
.match-list-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 480px;
  padding: 16px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.panel-filters {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.match-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
  min-height: 200px;
}

.list-pagination {
  display: flex;
  justify-content: center;
}
</style>
