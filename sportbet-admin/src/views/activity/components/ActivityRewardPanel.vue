<template>
  <div>
    <OrderQueryBar
      :query="query"
      :loading="loading"
      :show-order-no="false"
      :show-status="false"
      :show-time-range="false"
      @search="handleSearch"
      @reset="handleReset"
    />

    <div class="table-toolbar">
      <span class="total-text">共 {{ total }} 条</span>
    </div>

    <el-table v-loading="loading" :data="records" stripe border>
      <el-table-column prop="rewardNo" label="奖励单号" min-width="170" show-overflow-tooltip />
      <el-table-column prop="activityCode" label="活动编码" min-width="120" />
      <el-table-column prop="activityName" label="活动名称" min-width="140" />
      <el-table-column prop="rewardType" label="奖励类型" width="110" />
      <el-table-column prop="rewardAmount" label="奖励金额" min-width="120">
        <template #default="{ row }">{{ formatMoney(row.rewardAmount) }}</template>
      </el-table-column>
      <el-table-column prop="statusDesc" label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small">{{ row.statusDesc || row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="rewardedAt" label="发放时间" min-width="170">
        <template #default="{ row }">{{ formatDateTime(row.rewardedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="canAdminOnly"
            link
            type="warning"
            @click="handleReissue(row.rewardNo)"
          >
            补发
          </el-button>
        </template>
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
        @current-change="fetchList"
        @size-change="handleSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as activityApi from '@/api/activity'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import { useUserStore } from '@/stores/user'
import { buildOrderQueryParams, createOrderQuery } from '@/constants/orderStatus'
import { canAdminOnly as checkAdminOnly } from '@/utils/permission'
import { formatDateTime, formatMoney } from '@/utils/format'

const userStore = useUserStore()
const canAdminOnly = computed(() => checkAdminOnly(userStore.role))

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive(createOrderQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await activityApi.listActivityRewards(buildOrderQueryParams(query, null))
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
  Object.assign(query, createOrderQuery())
  fetchList()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchList()
}

async function handleReissue(rewardNo) {
  await ElMessageBox.confirm(`确定补发奖励 ${rewardNo}？`, '补发奖励', { type: 'warning' })
  await activityApi.reissueReward({ rewardNo })
  ElMessage.success('补发已触发')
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
