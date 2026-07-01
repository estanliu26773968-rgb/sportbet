<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="赛事ID">
        <el-input
          v-model="query.matchId"
          placeholder="赛事ID"
          clearable
          style="width: 140px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="玩法">
        <el-select v-model="query.marketType" clearable placeholder="全部" style="width: 120px">
          <el-option
            v-for="item in MARKET_TYPE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-toolbar">
      <span class="total-text">共 {{ records.length }} 个盘口</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="matchId" label="赛事ID" width="90" />
      <el-table-column prop="leagueName" label="联赛" min-width="130" show-overflow-tooltip />
      <el-table-column label="对阵" min-width="180">
        <template #default="{ row }">
          {{ row.homeTeam }} vs {{ row.awayTeam }}
        </template>
      </el-table-column>
      <el-table-column prop="marketTypeDesc" label="玩法" width="100" />
      <el-table-column prop="marketType" label="玩法编码" width="110" />
      <el-table-column prop="oddsCount" label="选项数" width="80" />
      <el-table-column prop="openCount" label="开放" width="70">
        <template #default="{ row }">
          <el-tag type="success" size="small">{{ row.openCount }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="suspendedCount" label="暂停" width="70">
        <template #default="{ row }">
          <el-tag type="warning" size="small">{{ row.suspendedCount }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="closedCount" label="关闭" width="70">
        <template #default="{ row }">
          <el-tag type="danger" size="small">{{ row.closedCount }}</el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as sportsbookApi from '@/api/sportsbook'
import { MARKET_TYPE_OPTIONS, buildOddsQueryParams, createOddsQuery } from '@/constants/sportsMatch'

const loading = ref(false)
const records = ref([])
const query = reactive(createOddsQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await sportsbookApi.listAdminMarkets(buildOddsQueryParams(query))
    records.value = res.data.data ?? []
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  fetchList()
}

function handleReset() {
  Object.assign(query, createOddsQuery())
  fetchList()
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
