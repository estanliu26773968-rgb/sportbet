<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="运动类型">
        <el-input
          v-model="query.sportType"
          placeholder="如 FOOTBALL"
          clearable
          style="width: 140px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="赛事状态">
        <el-select v-model="query.matchStatus" clearable placeholder="全部" style="width: 120px">
          <el-option
            v-for="item in MATCH_STATUS_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="联赛">
        <el-input
          v-model="query.leagueName"
          placeholder="联赛名称"
          clearable
          style="width: 160px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item label="主队">
        <el-input
          v-model="query.homeTeam"
          placeholder="主队名称"
          clearable
          style="width: 140px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 场赛事</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="matchId" label="赛事ID" width="90" />
      <el-table-column prop="sportType" label="运动" width="100" />
      <el-table-column prop="leagueName" label="联赛" min-width="140" show-overflow-tooltip />
      <el-table-column label="对阵" min-width="200">
        <template #default="{ row }">
          {{ row.homeTeam }} vs {{ row.awayTeam }}
        </template>
      </el-table-column>
      <el-table-column label="比分" width="90">
        <template #default="{ row }">
          {{ row.homeScore ?? 0 }} : {{ row.awayScore ?? 0 }}
        </template>
      </el-table-column>
      <el-table-column prop="matchStatusDesc" label="赛事状态" width="100">
        <template #default="{ row }">
          <el-tag :type="getMatchStatusTagType(row.matchStatusDesc)" size="small">
            {{ getMatchStatusLabel(row.matchStatusDesc) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="betStatusDesc" label="投注状态" width="90" />
      <el-table-column prop="startTime" label="开赛时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.startTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="80" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.matchId)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="fetchList"
        @size-change="handleSizeChange"
      />
    </div>

    <el-drawer v-model="drawerVisible" title="赛事详情" size="520px" destroy-on-close>
      <div v-loading="detailLoading">
        <el-descriptions v-if="detail" :column="1" border>
          <el-descriptions-item label="赛事ID">{{ detail.matchId }}</el-descriptions-item>
          <el-descriptions-item label="运动类型">{{ detail.sportType }}</el-descriptions-item>
          <el-descriptions-item label="联赛">{{ detail.leagueName }}</el-descriptions-item>
          <el-descriptions-item label="主队">{{ detail.homeTeam }}</el-descriptions-item>
          <el-descriptions-item label="客队">{{ detail.awayTeam }}</el-descriptions-item>
          <el-descriptions-item label="比分">
            {{ detail.homeScore ?? 0 }} : {{ detail.awayScore ?? 0 }}
          </el-descriptions-item>
          <el-descriptions-item label="赛事状态">
            <el-tag :type="getMatchStatusTagType(detail.matchStatusDesc)" size="small">
              {{ getMatchStatusLabel(detail.matchStatusDesc) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="投注状态">{{ detail.betStatusDesc }}</el-descriptions-item>
          <el-descriptions-item label="开赛时间">{{ formatDateTime(detail.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatDateTime(detail.endTime) }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as sportsbookApi from '@/api/sportsbook'
import {
  MATCH_STATUS_OPTIONS,
  buildMatchQueryParams,
  createMatchQuery,
  getMatchStatusLabel,
  getMatchStatusTagType,
} from '@/constants/sportsMatch'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive(createMatchQuery())

const drawerVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

async function fetchList() {
  loading.value = true
  try {
    const res = await sportsbookApi.listAdminMatches(buildMatchQueryParams(query))
    const data = res.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  Object.assign(query, createMatchQuery())
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

async function openDetail(matchId) {
  drawerVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    const res = await sportsbookApi.getAdminMatchDetail(matchId)
    detail.value = res.data.data
  } finally {
    detailLoading.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
