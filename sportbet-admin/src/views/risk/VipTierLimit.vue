<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">VIP等级限额</h2>
      <p class="page-desc">配置各 VIP 等级默认投注与亏损限额</p>
    </div>

    <div class="page-card">
      <div class="toolbar">
        <el-form :inline="true" :model="query" class="filter-form">
          <el-form-item label="VIP等级">
            <el-select v-model="query.vipTier" clearable>
              <el-option v-for="o in VIP_TIER_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
            </el-select>
          </el-form-item>
          <el-form-item><el-button type="primary" @click="loadData">查询</el-button></el-form-item>
        </el-form>
        <el-button v-if="canWrite" type="primary" @click="openDialog()">新增配置</el-button>
      </div>

      <el-table v-loading="loading" :data="records" stripe border>
        <el-table-column prop="vipTier" label="VIP等级" width="90" />
        <el-table-column prop="dailyBetLimit" label="日投注上限" width="110" align="right" />
        <el-table-column prop="dailyLossLimit" label="日亏损上限" width="110" align="right" />
        <el-table-column prop="dailyProfitLimit" label="日盈利上限" width="110" align="right" />
        <el-table-column prop="singleBetLimit" label="单注上限" width="100" align="right" />
        <el-table-column prop="singleParlayLimit" label="串关上限" width="100" align="right" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑VIP限额' : '新增VIP限额'" width="520px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="VIP等级">
          <el-select v-model="form.vipTier" style="width:100%">
            <el-option v-for="o in VIP_TIER_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="日投注上限"><el-input-number v-model="form.dailyBetLimit" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="日亏损上限"><el-input-number v-model="form.dailyLossLimit" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="日盈利上限"><el-input-number v-model="form.dailyProfitLimit" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="单注上限"><el-input-number v-model="form.singleBetLimit" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="串关上限"><el-input-number v-model="form.singleParlayLimit" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width:100%">
            <el-option v-for="o in LIMIT_STATUS_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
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
import { LIMIT_STATUS_OPTIONS, VIP_TIER_OPTIONS, labelOf } from '@/constants/risk'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, pageSize: 20, vipTier: '' })

const defaultForm = () => ({
  id: null,
  vipTier: 'VIP0',
  dailyBetLimit: null,
  dailyLossLimit: null,
  dailyProfitLimit: null,
  singleBetLimit: null,
  singleParlayLimit: null,
  status: 1,
})

const form = reactive(defaultForm())

async function loadData() {
  loading.value = true
  try {
    const params = { ...query, vipTier: query.vipTier || undefined }
    const res = await api.listVipTierLimits(params)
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
    await api.saveVipTierLimit({ ...form })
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
