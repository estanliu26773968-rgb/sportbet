<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">Exposure监控</h2>
      <p class="page-desc">实时盘口敞口与预占流水监控</p>
    </div>

    <div class="page-card" style="margin-bottom:16px">
      <div class="section-header">
        <h3>盘口敞口</h3>
        <el-form :inline="true" :model="marketQuery" class="filter-form">
          <el-form-item label="赛事ID"><el-input v-model="marketQuery.matchId" clearable /></el-form-item>
          <el-form-item label="盘口ID"><el-input v-model="marketQuery.oddsId" clearable /></el-form-item>
          <el-form-item><el-button type="primary" @click="loadMarkets">刷新</el-button></el-form-item>
        </el-form>
      </div>

      <el-table v-loading="marketLoading" :data="markets" stripe border>
        <el-table-column prop="matchId" label="赛事ID" width="90" />
        <el-table-column prop="oddsId" label="盘口ID" width="90" />
        <el-table-column prop="marketType" label="玩法" width="100" />
        <el-table-column prop="selection" label="选项" width="90" />
        <el-table-column prop="maxExposure" label="上限" width="110" align="right" />
        <el-table-column prop="currentExposure" label="已确认" width="110" align="right" />
        <el-table-column prop="reservedExposure" label="预占" width="110" align="right" />
        <el-table-column prop="availableExposure" label="可用" width="110" align="right" />
        <el-table-column prop="utilizationRate" label="利用率" width="90" align="right">
          <template #default="{ row }">
            <el-tag :type="utilizationType(row)">{{ formatRate(row.utilizationRate, row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updatedAt" label="更新时间" width="160" />
      </el-table>

      <el-pagination
        v-model:current-page="marketQuery.page"
        v-model:page-size="marketQuery.pageSize"
        :total="marketTotal"
        layout="total, prev, pager, next"
        style="margin-top:16px"
        @current-change="loadMarkets"
      />
    </div>

    <div class="page-card">
      <div class="section-header">
        <h3>预占流水</h3>
        <el-form :inline="true" :model="reservationQuery" class="filter-form">
          <el-form-item label="用户ID"><el-input v-model="reservationQuery.userId" clearable /></el-form-item>
          <el-form-item label="订单号"><el-input v-model="reservationQuery.bizOrderNo" clearable /></el-form-item>
          <el-form-item label="状态">
            <el-select v-model="reservationQuery.state" clearable>
              <el-option v-for="o in EXPOSURE_RESERVATION_STATES" :key="o.value" :label="o.label" :value="o.value" />
            </el-select>
          </el-form-item>
          <el-form-item><el-button type="primary" @click="loadReservations">刷新</el-button></el-form-item>
        </el-form>
      </div>

      <el-table v-loading="reservationLoading" :data="reservations" stripe border>
        <el-table-column prop="reservationNo" label="预占号" width="160" />
        <el-table-column prop="bizType" label="业务" width="100" />
        <el-table-column prop="bizOrderNo" label="订单号" width="140" show-overflow-tooltip />
        <el-table-column prop="userId" label="用户ID" width="90" />
        <el-table-column prop="totalLiability" label="赔付责任" width="110" align="right" />
        <el-table-column prop="stateLabel" label="状态" width="90" />
        <el-table-column prop="expireAt" label="过期时间" width="160" />
        <el-table-column prop="createdAt" label="创建时间" width="160" />
      </el-table>

      <el-pagination
        v-model:current-page="reservationQuery.page"
        v-model:page-size="reservationQuery.pageSize"
        :total="reservationTotal"
        layout="total, prev, pager, next"
        style="margin-top:16px"
        @current-change="loadReservations"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as api from '@/api/riskControl'
import { EXPOSURE_RESERVATION_STATES, labelOf } from '@/constants/risk'

const marketLoading = ref(false)
const reservationLoading = ref(false)
const markets = ref([])
const reservations = ref([])
const marketTotal = ref(0)
const reservationTotal = ref(0)

const marketQuery = reactive({ page: 1, pageSize: 20, matchId: '', oddsId: '' })
const reservationQuery = reactive({ page: 1, pageSize: 20, userId: '', bizOrderNo: '', state: '' })

function formatRate(rate, row) {
  if (rate != null) {
    const pct = Number(rate) <= 1 ? Number(rate) * 100 : Number(rate)
    return `${pct.toFixed(1)}%`
  }
  if (row?.maxExposure > 0) {
    const used = Number(row.currentExposure || 0) + Number(row.reservedExposure || 0)
    return `${((used / row.maxExposure) * 100).toFixed(1)}%`
  }
  return '-'
}

function utilizationType(row) {
  const rate = row.utilizationRate ?? (
    row.maxExposure > 0
      ? (Number(row.currentExposure || 0) + Number(row.reservedExposure || 0)) / row.maxExposure
      : 0
  )
  if (rate >= 0.9) return 'danger'
  if (rate >= 0.7) return 'warning'
  return 'success'
}

async function loadMarkets() {
  marketLoading.value = true
  try {
    const params = {
      ...marketQuery,
      matchId: marketQuery.matchId || undefined,
      oddsId: marketQuery.oddsId || undefined,
    }
    const res = await api.listMarketExposure(params)
    const list = res.data.data?.records ?? res.data.data ?? []
    markets.value = list
    marketTotal.value = res.data.data?.total ?? list.length
  } finally {
    marketLoading.value = false
  }
}

async function loadReservations() {
  reservationLoading.value = true
  try {
    const params = {
      ...reservationQuery,
      userId: reservationQuery.userId || undefined,
      bizOrderNo: reservationQuery.bizOrderNo || undefined,
      state: reservationQuery.state || undefined,
    }
    const res = await api.listExposureReservations(params)
    const list = res.data.data?.records ?? res.data.data ?? []
    reservations.value = list.map((row) => ({
      ...row,
      stateLabel: row.stateLabel ?? labelOf(EXPOSURE_RESERVATION_STATES, row.state),
    }))
    reservationTotal.value = res.data.data?.total ?? list.length
  } finally {
    reservationLoading.value = false
  }
}

onMounted(() => {
  loadMarkets()
  loadReservations()
})
</script>

<style scoped lang="scss">
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;

  h3 {
    margin: 0;
    line-height: 32px;
  }
}
</style>
