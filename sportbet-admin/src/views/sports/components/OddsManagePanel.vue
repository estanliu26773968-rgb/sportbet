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
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable placeholder="全部" style="width: 100px">
          <el-option
            v-for="item in ODDS_STATUS_OPTIONS"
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

    <el-alert
      v-if="!userStore.canWrite"
      type="info"
      :closable="false"
      show-icon
      title="当前角色仅可查看，修改赔率需 ADMIN 或 OPERATOR 权限。"
      class="info-alert"
    />

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条赔率</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="oddsId" label="赔率ID" width="90" />
      <el-table-column prop="matchId" label="赛事ID" width="90" />
      <el-table-column label="对阵" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.homeTeam }} vs {{ row.awayTeam }}
        </template>
      </el-table-column>
      <el-table-column prop="marketTypeDesc" label="玩法" width="90" />
      <el-table-column prop="selectionDesc" label="选项" width="70" />
      <el-table-column prop="handicap" label="盘口" width="80">
        <template #default="{ row }">{{ row.handicap ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="odds" label="赔率" width="90" />
      <el-table-column prop="statusDesc" label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="getOddsStatusTagType(row.status)" size="small">
            {{ row.statusDesc }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="version" label="版本" width="70" />
      <el-table-column label="操作" width="80" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="userStore.canWrite"
            link
            type="primary"
            @click="openEdit(row)"
          >
            编辑
          </el-button>
          <span v-else class="readonly-hint">只读</span>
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

    <el-dialog v-model="editVisible" title="编辑赔率" width="440px" destroy-on-close>
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="赔率ID">
          <span>{{ editForm.oddsId }}</span>
        </el-form-item>
        <el-form-item label="选项">
          <span>{{ editForm.selectionDesc }} ({{ editForm.marketTypeDesc }})</span>
        </el-form-item>
        <el-form-item label="赔率" required>
          <el-input v-model="editForm.odds" placeholder="≥ 1.01" style="width: 200px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="editForm.status" style="width: 200px">
            <el-option
              v-for="item in ODDS_STATUS_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as sportsbookApi from '@/api/sportsbook'
import {
  MARKET_TYPE_OPTIONS,
  ODDS_STATUS_OPTIONS,
  buildOddsQueryParams,
  createOddsQuery,
  getOddsStatusTagType,
} from '@/constants/sportsMatch'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive(createOddsQuery())

const editVisible = ref(false)
const editForm = reactive({
  oddsId: null,
  selectionDesc: '',
  marketTypeDesc: '',
  odds: '',
  status: 0,
})

async function fetchList() {
  loading.value = true
  try {
    const res = await sportsbookApi.listAdminOdds(buildOddsQueryParams(query))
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
  Object.assign(query, createOddsQuery())
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function openEdit(row) {
  editForm.oddsId = row.oddsId
  editForm.selectionDesc = row.selectionDesc
  editForm.marketTypeDesc = row.marketTypeDesc
  editForm.odds = String(row.odds)
  editForm.status = row.status
  editVisible.value = true
}

async function handleSubmit() {
  const odds = Number(editForm.odds)
  if (!odds || odds < 1.01) {
    ElMessage.warning('赔率必须 ≥ 1.01')
    return
  }
  submitting.value = true
  try {
    const res = await sportsbookApi.updateAdminOdds({
      oddsId: editForm.oddsId,
      odds,
      status: editForm.status,
    })
    ElMessage.success(res.data.data?.message || '赔率已更新')
    editVisible.value = false
    fetchList()
  } finally {
    submitting.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped lang="scss">
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
.readonly-hint {
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
