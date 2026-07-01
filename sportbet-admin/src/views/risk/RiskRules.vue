<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">风险规则</h2>
      <p class="page-desc">风控评分引擎规则列表（只读）</p>
    </div>

    <div class="page-card">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="维度">
          <el-select v-model="query.dimension" clearable>
            <el-option v-for="o in RISK_RULE_DIMENSIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="动作">
          <el-select v-model="query.action" clearable>
            <el-option v-for="o in RISK_RULE_ACTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable>
            <el-option v-for="o in RISK_RULE_STATUSES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item><el-button type="primary" @click="loadData">查询</el-button></el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="ruleCode" label="规则编码" width="160" />
        <el-table-column prop="ruleName" label="规则名称" width="140" />
        <el-table-column prop="dimensionLabel" label="维度" width="100" />
        <el-table-column prop="scoreWeight" label="权重" width="70" align="right" />
        <el-table-column prop="actionLabel" label="动作" width="90" />
        <el-table-column prop="conditionJson" label="条件" min-width="200" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="70" align="right" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column prop="updateTime" label="更新时间" width="160" />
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
import {
  RISK_RULE_ACTIONS,
  RISK_RULE_DIMENSIONS,
  RISK_RULE_STATUSES,
  labelOf,
} from '@/constants/risk'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, dimension: '', action: '', status: '' })

async function loadData() {
  loading.value = true
  try {
    const params = {
      ...query,
      dimension: query.dimension || undefined,
      action: query.action || undefined,
      status: query.status === '' ? undefined : query.status,
    }
    const res = await api.listRiskRules(params)
    const list = res.data.data?.records ?? res.data.data ?? []
    records.value = list.map((row) => ({
      ...row,
      dimensionLabel: row.dimensionLabel ?? labelOf(RISK_RULE_DIMENSIONS, row.dimension),
      actionLabel: row.actionLabel ?? labelOf(RISK_RULE_ACTIONS, row.action),
      statusLabel: row.statusLabel ?? labelOf(RISK_RULE_STATUSES, row.status),
    }))
    total.value = res.data.data?.total ?? list.length
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>
