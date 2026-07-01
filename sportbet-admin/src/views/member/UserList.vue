<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">会员管理</h2>
    </div>

    <div class="page-card">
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
        <el-form-item label="用户名">
          <el-input
            v-model="query.username"
            placeholder="用户名"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input
            v-model="query.phone"
            placeholder="手机号"
            clearable
            style="width: 150px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input
            placeholder="接口开发中"
            disabled
            style="width: 160px"
          />
        </el-form-item>
        <el-form-item label="代理ID">
          <el-input
            placeholder="接口开发中"
            disabled
            style="width: 140px"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option
              v-for="item in USER_STATUS_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="注册时间">
          <el-date-picker
            v-model="registerRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始"
            end-placeholder="结束"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 360px"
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
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="inviteCode" label="邀请码" min-width="110" />
        <el-table-column prop="agentId" label="代理ID" width="100">
          <template #default="{ row }">
            {{ row.agentId ?? '—' }}
          </template>
        </el-table-column>
        <el-table-column prop="statusDesc" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="getUserStatusTagType(row.status)" size="small">
              {{ row.statusDesc || getUserStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="kycStatus" label="KYC" width="90">
          <template #default="{ row }">
            <el-tag :type="getKycTagType(row.kycStatus)" size="small">
              {{ getKycLabel(row.kycStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="registerTime" label="注册时间" min-width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.registerTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginAt" label="最后登录" min-width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.lastLoginAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row.userId)">详情</el-button>
            <template v-if="userStore.canWrite">
              <el-button
                v-if="row.status === 1"
                link
                type="warning"
                @click="handleFreeze(row)"
              >
                冻结
              </el-button>
              <el-button
                v-else-if="row.status === 2"
                link
                type="success"
                @click="handleUnfreeze(row)"
              >
                解冻
              </el-button>
            </template>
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
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as userApi from '@/api/user'
import { useUserStore } from '@/stores/user'
import { formatDateTime } from '@/utils/format'
import {
  USER_STATUS_OPTIONS,
  getKycLabel,
  getKycTagType,
  getUserStatusLabel,
  getUserStatusTagType,
} from '@/constants/userStatus'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const registerRange = ref(null)

const query = reactive({
  pageNum: 1,
  pageSize: 20,
  userId: '',
  username: '',
  phone: '',
  status: undefined,
})

function buildParams() {
  const params = {
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
  if (query.userId) {
    params.userId = Number(query.userId)
  }
  if (query.username) {
    params.username = query.username.trim()
  }
  if (query.phone) {
    params.phone = query.phone.trim()
  }
  if (query.status !== undefined && query.status !== null && query.status !== '') {
    params.status = query.status
  }
  if (registerRange.value?.[0]) {
    params.registerStart = registerRange.value[0]
  }
  if (registerRange.value?.[1]) {
    params.registerEnd = registerRange.value[1]
  }
  return params
}

async function fetchList() {
  loading.value = true
  try {
    const res = await userApi.listUsers(buildParams())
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
  query.pageNum = 1
  query.pageSize = 20
  query.userId = ''
  query.username = ''
  query.phone = ''
  query.status = undefined
  registerRange.value = null
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

function goDetail(userId) {
  router.push(`/member/${userId}`)
}

async function handleFreeze(row) {
  await ElMessageBox.confirm(`确定冻结用户 ${row.username}？`, '冻结用户', { type: 'warning' })
  await userApi.freezeUser({ userId: row.userId })
  ElMessage.success('用户已冻结')
  fetchList()
}

async function handleUnfreeze(row) {
  await ElMessageBox.confirm(`确定解冻用户 ${row.username}？`, '解冻用户', { type: 'warning' })
  await userApi.unfreezeUser({ userId: row.userId })
  ElMessage.success('用户已解冻')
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
