<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">盘口限额</h2>
      <p class="page-desc">按盘口选项配置最大敞口与最大赔付</p>
    </div>

    <div class="page-card">
      <div class="toolbar">
        <el-form :inline="true" :model="query" class="filter-form">
          <el-form-item label="盘口ID"><el-input v-model="query.oddsId" clearable /></el-form-item>
          <el-form-item><el-button type="primary" @click="loadData">查询</el-button></el-form-item>
        </el-form>
        <el-button v-if="canWrite" type="primary" @click="openDialog()">新增配置</el-button>
      </div>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="oddsId" label="盘口ID" width="100" />
        <el-table-column prop="marketMaxExposure" label="最大敞口" width="120" align="right" />
        <el-table-column prop="marketMaxPayout" label="最大赔付" width="120" align="right" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column prop="updatedAt" label="更新时间" width="160" />
        <el-table-column v-if="canWrite" label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑盘口限额' : '新增盘口限额'" width="480px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="盘口ID"><el-input-number v-model="form.oddsId" :min="1" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="最大敞口"><el-input-number v-model="form.marketMaxExposure" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="最大赔付"><el-input-number v-model="form.marketMaxPayout" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width:100%">
            <el-option v-for="o in LIMIT_STATUS_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/riskControl'
import { LIMIT_STATUS_OPTIONS, labelOf } from '@/constants/risk'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, oddsId: '' })

const defaultForm = () => ({
  id: null,
  oddsId: null,
  marketMaxExposure: null,
  marketMaxPayout: null,
  status: 1,
  remark: '',
})

const form = reactive(defaultForm())

async function loadData() {
  loading.value = true
  try {
    const params = { ...query, oddsId: query.oddsId || undefined, scope: 'ODDS' }
    const res = await api.listMarketLimits(params)
    const list = res.data.data?.records ?? res.data.data ?? []
    records.value = list.map((row) => ({
      ...row,
      statusLabel: row.statusLabel ?? labelOf(LIMIT_STATUS_OPTIONS, row.status),
    }))
    total.value = res.data.data?.total ?? list.length
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  Object.assign(form, defaultForm(), row ?? {})
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  try {
    await api.saveMarketLimit({ ...form, scope: 'ODDS' })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}
</style>
