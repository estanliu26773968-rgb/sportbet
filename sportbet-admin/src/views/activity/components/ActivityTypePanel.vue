<template>
  <div>
    <div v-loading="configLoading">
      <template v-if="detail">
        <el-descriptions :column="2" border class="config-card">
          <el-descriptions-item label="活动编码">{{ detail.activityCode }}</el-descriptions-item>
          <el-descriptions-item label="活动名称">{{ detail.activityName }}</el-descriptions-item>
          <el-descriptions-item label="活动类型">{{ detail.activityTypeDesc }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="detail.status === 1 ? 'success' : 'info'" size="small">
              {{ detail.statusDesc }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="预算">{{ formatMoney(detail.budget) }}</el-descriptions-item>
          <el-descriptions-item label="已用预算">{{ formatMoney(detail.usedBudget) }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ formatDateTime(detail.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatDateTime(detail.endTime) }}</el-descriptions-item>
          <el-descriptions-item label="活动说明" :span="2">{{ detail.description || '—' }}</el-descriptions-item>
          <el-descriptions-item label="规则 JSON" :span="2">
            <pre class="rules-json">{{ detail.rulesJson || '—' }}</pre>
          </el-descriptions-item>
        </el-descriptions>

        <el-alert
          v-if="!userStore.canWrite"
          type="info"
          :closable="false"
          show-icon
          title="当前角色仅可查看，修改活动配置需 ADMIN 或 OPERATOR 权限。"
          class="info-alert"
        />

        <el-form
          v-if="userStore.canWrite"
          :model="form"
          label-width="100px"
          class="edit-form"
          @submit.prevent
        >
          <el-form-item label="活动说明">
            <el-input v-model="form.description" type="textarea" :rows="2" style="width: 560px" />
          </el-form-item>
          <el-form-item label="规则 JSON">
            <el-input v-model="form.rulesJson" type="textarea" :rows="6" style="width: 560px" />
          </el-form-item>
          <el-form-item label="预算">
            <el-input v-model="form.budget" style="width: 200px" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 200px">
              <el-option
                v-for="item in ACTIVITY_STATUS_OPTIONS"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="handleSave">保存配置</el-button>
            <el-button @click="resetForm">重置</el-button>
          </el-form-item>
        </el-form>
      </template>
    </div>

    <h4 v-if="showRecords" class="sub-title">参与记录</h4>
    <template v-if="showRecords">
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="用户ID">
        <el-input
          v-model="query.userId"
          placeholder="用户ID"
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
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="recordNo" label="记录号" min-width="160" show-overflow-tooltip />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="targetAmount" label="目标金额" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.targetAmount) }}</template>
      </el-table-column>
      <el-table-column prop="currentAmount" label="当前进度" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.currentAmount) }}</template>
      </el-table-column>
      <el-table-column prop="rewardAmount" label="奖励金额" min-width="110">
        <template #default="{ row }">{{ formatMoney(row.rewardAmount) }}</template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small">{{ row.statusDesc }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="rewardedAt" label="发放时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.rewardedAt) }}</template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="fetchRecords"
        @size-change="handleSizeChange"
      />
    </div>
    </template>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as activityApi from '@/api/activity'
import {
  ACTIVITY_STATUS_OPTIONS,
  buildActivityRecordParams,
  createActivityRecordQuery,
} from '@/constants/activity'
import { useUserStore } from '@/stores/user'
import { formatDateTime, formatMoney } from '@/utils/format'

const props = defineProps({
  activityType: {
    type: String,
    required: true,
  },
  showRecords: {
    type: Boolean,
    default: true,
  },
})

const userStore = useUserStore()
const configLoading = ref(false)
const loading = ref(false)
const submitting = ref(false)
const detail = ref(null)
const records = ref([])
const total = ref(0)
const query = reactive(createActivityRecordQuery(props.activityType))

const form = reactive({
  description: '',
  rulesJson: '',
  budget: '',
  status: 1,
})

async function fetchConfig() {
  configLoading.value = true
  try {
    const res = await activityApi.getActivityByType(props.activityType)
    detail.value = res.data.data
    resetForm()
  } finally {
    configLoading.value = false
  }
}

function resetForm() {
  if (!detail.value) return
  form.description = detail.value.description || ''
  form.rulesJson = detail.value.rulesJson || ''
  form.budget = detail.value.budget != null ? String(detail.value.budget) : ''
  form.status = detail.value.status ?? 1
}

async function handleSave() {
  if (!detail.value) return
  submitting.value = true
  try {
    const payload = {
      activityId: detail.value.activityId,
      description: form.description,
      rulesJson: form.rulesJson,
      status: form.status,
    }
    if (form.budget !== '') {
      payload.budget = Number(form.budget)
    }
    const res = await activityApi.updateActivity(payload)
    ElMessage.success(res.data.data?.message || '配置已保存')
    await fetchConfig()
  } finally {
    submitting.value = false
  }
}

async function fetchRecords() {
  loading.value = true
  try {
    const res = await activityApi.listActivityRecords(buildActivityRecordParams(query))
    const data = res.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchRecords()
}

function handleReset() {
  Object.assign(query, createActivityRecordQuery(props.activityType))
  fetchRecords()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchRecords()
}

watch(
  () => props.activityType,
  (type) => {
    Object.assign(query, createActivityRecordQuery(type))
    fetchConfig()
    if (props.showRecords) {
      fetchRecords()
    }
  },
)

onMounted(() => {
  fetchConfig()
  if (props.showRecords) {
    fetchRecords()
  }
})
</script>

<style scoped lang="scss">
.config-card {
  margin-bottom: 20px;
}
.rules-json {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 12px;
  color: var(--text-secondary);
}
.edit-form {
  margin-bottom: 24px;
}
.sub-title {
  margin: 8px 0 12px;
  font-size: 14px;
  font-weight: 600;
}
.total-text {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
