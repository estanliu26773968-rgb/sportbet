<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">代理佣金配置</h2>
      <p class="page-desc">配置代理等级、各品类佣金比例、结算周期与自动发放</p>
    </div>

    <div class="page-card" style="margin-bottom:16px">
      <h3>全局规则</h3>
      <el-form :model="configForm" label-width="120px" style="margin-top:12px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="计算模式">
              <el-select v-model="configForm.calcMode" style="width:100%">
                <el-option v-for="o in COMMISSION_CALC_MODES" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="结算周期">
              <el-select v-model="configForm.settleCycle" style="width:100%">
                <el-option v-for="o in COMMISSION_SETTLE_CYCLES" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最大层级">
              <el-input-number v-model="configForm.maxAgentLevels" :min="0" />
              <span class="hint">0=无限</span>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8"><el-form-item label="投注权重"><el-input-number v-model="configForm.validBetWeight" :min="0" :max="1" :step="0.1" :precision="2" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="亏损权重"><el-input-number v-model="configForm.netLossWeight" :min="0" :max="1" :step="0.1" :precision="2" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="自动发放"><el-switch v-model="configForm.autoIssueEnabled" /></el-form-item></el-col>
        </el-row>
        <el-form-item>
          <el-button v-if="canWrite" type="primary" :loading="savingConfig" @click="saveConfig">保存全局配置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card">
      <div class="toolbar">
        <h3>代理等级</h3>
        <el-button v-if="canWrite" type="primary" @click="openLevelDialog()">新增等级</el-button>
      </div>
      <el-table v-loading="loading" :data="levels" stripe border>
        <el-table-column prop="levelName" label="等级名称" width="100" />
        <el-table-column prop="levelCode" label="编码" width="100" />
        <el-table-column prop="sportsRate" label="体育" width="80" align="right" />
        <el-table-column prop="lotteryRate" label="彩票" width="80" align="right" />
        <el-table-column prop="liveRate" label="真人" width="80" align="right" />
        <el-table-column prop="slotRate" label="电子" width="80" align="right" />
        <el-table-column prop="chessRate" label="棋牌" width="80" align="right" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column v-if="canWrite" label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openLevelDialog(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="levelDialog" :title="levelForm.id ? '编辑等级' : '新增等级'" width="520px">
      <el-form :model="levelForm" label-width="90px">
        <el-form-item label="编码"><el-input v-model="levelForm.levelCode" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="levelForm.levelName" /></el-form-item>
        <el-form-item label="体育比例"><el-input-number v-model="levelForm.sportsRate" :min="0" :max="1" :step="0.001" :precision="4" /></el-form-item>
        <el-form-item label="彩票比例"><el-input-number v-model="levelForm.lotteryRate" :min="0" :max="1" :step="0.001" :precision="4" /></el-form-item>
        <el-form-item label="真人比例"><el-input-number v-model="levelForm.liveRate" :min="0" :max="1" :step="0.001" :precision="4" /></el-form-item>
        <el-form-item label="电子比例"><el-input-number v-model="levelForm.slotRate" :min="0" :max="1" :step="0.001" :precision="4" /></el-form-item>
        <el-form-item label="棋牌比例"><el-input-number v-model="levelForm.chessRate" :min="0" :max="1" :step="0.001" :precision="4" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="levelForm.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="levelDialog = false">取消</el-button>
        <el-button type="primary" @click="saveLevel">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/agentCommission'
import { COMMISSION_CALC_MODES, COMMISSION_SETTLE_CYCLES } from '@/constants/agentCommission'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const loading = ref(false)
const savingConfig = ref(false)
const levels = ref([])
const levelDialog = ref(false)

const configForm = reactive({
  id: null, calcMode: 'MIXED', settleCycle: 'DAILY', maxAgentLevels: 3,
  validBetWeight: 0.6, netLossWeight: 0.4, autoIssueEnabled: false, status: 'ENABLED',
})

const levelForm = reactive({
  id: null, levelCode: '', levelName: '', sportsRate: 0.005, lotteryRate: 0.005,
  liveRate: 0.005, slotRate: 0.006, chessRate: 0.004, sortOrder: 1, status: 'ENABLED',
})

async function loadData() {
  loading.value = true
  try {
    const [levelRes, configRes] = await Promise.all([api.listAgentLevels(), api.getAgentCommissionConfig()])
    levels.value = levelRes.data.data ?? []
    Object.assign(configForm, configRes.data.data ?? {})
    configForm.autoIssueEnabled = !!configRes.data.data?.autoIssueEnabled
  } finally { loading.value = false }
}

function openLevelDialog(row) {
  if (row) Object.assign(levelForm, row)
  else Object.assign(levelForm, { id: null, levelCode: '', levelName: '', sportsRate: 0.005, lotteryRate: 0.005, liveRate: 0.005, slotRate: 0.006, chessRate: 0.004, sortOrder: levels.value.length + 1, status: 'ENABLED' })
  levelDialog.value = true
}

async function saveLevel() {
  await api.saveAgentLevel({ ...levelForm })
  ElMessage.success('等级已保存')
  levelDialog.value = false
  loadData()
}

async function saveConfig() {
  savingConfig.value = true
  try {
    await api.saveAgentCommissionConfig({ ...configForm })
    ElMessage.success('配置已保存')
  } finally { savingConfig.value = false }
}

onMounted(loadData)
</script>

<style scoped>.hint { margin-left:8px; color:#999; font-size:12px; }</style>
