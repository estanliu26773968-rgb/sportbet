<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">风险报表</h2>
      <p class="page-desc">敞口利用率与赔付风险统计</p>
    </div>

    <div class="page-card">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="统计周期">
          <el-radio-group v-model="query.period" @change="loadData">
            <el-radio-button v-for="o in RISK_REPORT_PERIODS" :key="o.value" :value="o.value">{{ o.label }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="维度">
          <el-select v-model="query.dimensionType" clearable>
            <el-option v-for="o in RISK_REPORT_DIMENSIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="loadData">查询</el-button></el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="reportDate" label="日期" width="110" />
        <el-table-column prop="dimensionTypeLabel" label="维度" width="80" />
        <el-table-column prop="dimensionId" label="维度ID" width="100" />
        <el-table-column prop="dimensionName" label="名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="betAmount" label="投注额" width="110" align="right" />
        <el-table-column prop="payoutAmount" label="赔付额" width="110" align="right" />
        <el-table-column prop="currentExposure" label="当前敞口" width="110" align="right" />
        <el-table-column prop="maxExposure" label="敞口上限" width="110" align="right" />
        <el-table-column prop="reservedExposure" label="预占敞口" width="110" align="right" />
        <el-table-column prop="utilizationRate" label="利用率" width="90" align="right">
          <template #default="{ row }">
            <el-tag :type="row.utilizationRate >= 0.9 ? 'danger' : row.utilizationRate >= 0.7 ? 'warning' : 'success'">
              {{ formatRate(row.utilizationRate) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.pageSize"
        :total="total"
        layout="total, prev, pager, next"
        style="margin-top:16px"
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as api from '@/api/riskControl'
import { RISK_REPORT_DIMENSIONS, RISK_REPORT_PERIODS, labelOf } from '@/constants/risk'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, period: 'TODAY', dimensionType: '' })

function formatRate(rate) {
  if (rate == null) return '-'
  const pct = Number(rate) <= 1 ? Number(rate) * 100 : Number(rate)
  return `${pct.toFixed(1)}%`
}

async function loadData() {
  loading.value = true
  try {
    const params = {
      ...query,
      dimensionType: query.dimensionType || undefined,
    }
    const res = await api.getExposureReport(params)
    const list = res.data.data?.records ?? res.data.data ?? []
    records.value = list.map((row) => ({
      ...row,
      dimensionTypeLabel: row.dimensionTypeLabel ?? labelOf(RISK_REPORT_DIMENSIONS, row.dimensionType),
    }))
    total.value = res.data.data?.total ?? list.length
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>
