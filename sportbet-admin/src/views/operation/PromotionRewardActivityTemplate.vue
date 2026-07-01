<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">推荐鼓励金模板</h2>
      <p class="page-desc">支持多活动并行，每活动独立档位、风控与自动发放配置</p>
    </div>
    <div class="page-card">
      <div class="toolbar">
        <el-button v-if="canWrite" type="primary" @click="openDialog()">新建活动</el-button>
      </div>
      <el-table v-loading="loading" :data="activities" stripe border>
        <el-table-column prop="sortOrder" label="排序" width="70" align="center" />
        <el-table-column prop="activityName" label="活动名称" min-width="140" />
        <el-table-column prop="activityCode" label="活动编码" width="160" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column prop="startTime" label="开始时间" min-width="160" />
        <el-table-column prop="endTime" label="结束时间" min-width="160" />
        <el-table-column label="自动发放" width="90" align="center">
          <template #default="{ row }">{{ row.autoIssueEnabled ? '开启' : '关闭' }}</template>
        </el-table-column>
        <el-table-column v-if="canWrite" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="isAdmin" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑活动' : '新建活动'" width="900px" destroy-on-close>
      <el-form :model="form" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="活动名称" required><el-input v-model="form.activityName" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="活动编码" required><el-input v-model="form.activityCode" /></el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开始时间" required>
              <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" required>
              <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width:100%">
                <el-option v-for="o in PROMOTION_REWARD_ACTIVITY_STATUS" :key="o.value" :label="o.label" :value="o.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="自动发放">
              <el-switch v-model="form.autoIssueEnabled" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="参与条件">
          <el-input v-model="form.joinCondition" type="textarea" :rows="2" placeholder='{"minDirectMembers":0,"requireKyc":false}' />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>

        <el-divider>奖励档位（支持无限新增）</el-divider>
        <el-button type="primary" link @click="addTier">+ 新增档位</el-button>
        <el-table :data="form.tiers" border size="small" style="margin-top:12px">
          <el-table-column label="档位名称" width="100">
            <template #default="{ row }"><el-input v-model="row.levelName" /></template>
          </el-table-column>
          <el-table-column label="推荐人数" width="100">
            <template #default="{ row }"><el-input-number v-model="row.requiredReferrals" :min="1" /></template>
          </el-table-column>
          <el-table-column label="单人流水" width="120">
            <template #default="{ row }"><el-input-number v-model="row.requiredTurnover" :min="1" :precision="2" /></template>
          </el-table-column>
          <el-table-column label="奖励金额" width="120">
            <template #default="{ row }"><el-input-number v-model="row.rewardAmount" :min="1" :precision="2" /></template>
          </el-table-column>
          <el-table-column label="排序" width="80">
            <template #default="{ row }"><el-input-number v-model="row.sortOrder" :min="0" /></template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{ $index }">
              <el-button link type="danger" @click="form.tiers.splice($index, 1)">删</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-divider>风控规则</el-divider>
        <el-row :gutter="16">
          <el-col :span="6"><el-form-item label="同IP限制"><el-switch v-model="form.riskRule.sameIpEnabled" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="阈值"><el-input-number v-model="form.riskRule.sameIpThreshold" :min="2" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="同设备限制"><el-switch v-model="form.riskRule.sameDeviceEnabled" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="阈值"><el-input-number v-model="form.riskRule.sameDeviceThreshold" :min="2" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="6"><el-form-item label="同银行卡"><el-switch v-model="form.riskRule.sameBankEnabled" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="阈值"><el-input-number v-model="form.riskRule.sameBankThreshold" :min="2" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="同实名"><el-switch v-model="form.riskRule.sameRealnameEnabled" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="阈值"><el-input-number v-model="form.riskRule.sameRealnameThreshold" :min="2" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="命中自动拉黑"><el-switch v-model="form.riskRule.autoBlockEnabled" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as api from '@/api/promotionReward'
import { PROMOTION_REWARD_ACTIVITY_STATUS } from '@/constants/promotionReward'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const isAdmin = computed(() => userStore.role?.toUpperCase() === 'ADMIN')

const loading = ref(false)
const saving = ref(false)
const activities = ref([])
const dialogVisible = ref(false)

const defaultRiskRule = () => ({
  sameIpEnabled: true, sameIpThreshold: 2,
  sameDeviceEnabled: true, sameDeviceThreshold: 2,
  sameBankEnabled: true, sameBankThreshold: 2,
  sameRealnameEnabled: true, sameRealnameThreshold: 2,
  autoBlockEnabled: true,
})

const form = reactive({
  id: null,
  activityName: '',
  activityCode: '',
  startTime: '',
  endTime: '',
  status: 'ENABLED',
  joinCondition: '{"minDirectMembers":0,"requireKyc":false}',
  autoIssueEnabled: false,
  sortOrder: 1,
  remark: '',
  tiers: [],
  riskRule: defaultRiskRule(),
})

function addTier() {
  form.tiers.push({
    levelName: `档位${form.tiers.length + 1}`,
    requiredReferrals: 3,
    requiredTurnover: 300,
    rewardAmount: 50,
    sortOrder: form.tiers.length + 1,
    status: 'ENABLED',
  })
}

async function loadData() {
  loading.value = true
  try {
    const res = await api.listRewardActivities()
    activities.value = res.data.data ?? []
  } finally {
    loading.value = false
  }
}

async function openDialog(row) {
  if (row?.id) {
    const res = await api.getRewardActivity(row.id)
    const data = res.data.data ?? {}
    Object.assign(form, {
      id: data.id,
      activityName: data.activityName,
      activityCode: data.activityCode,
      startTime: data.startTime,
      endTime: data.endTime,
      status: data.status,
      joinCondition: data.joinCondition || '',
      autoIssueEnabled: !!data.autoIssueEnabled,
      sortOrder: data.sortOrder,
      remark: data.remark || '',
      tiers: (data.tiers ?? []).map((t) => ({
        id: t.id,
        levelName: t.levelName,
        requiredReferrals: t.requiredReferrals,
        requiredTurnover: Number(t.requiredTurnover),
        rewardAmount: Number(t.rewardAmount),
        sortOrder: t.sortOrder,
        status: t.status,
      })),
      riskRule: { ...defaultRiskRule(), ...(data.riskRule ?? {}) },
    })
  } else {
    Object.assign(form, {
      id: null,
      activityName: '',
      activityCode: '',
      startTime: '',
      endTime: '',
      status: 'ENABLED',
      joinCondition: '{"minDirectMembers":0,"requireKyc":false}',
      autoIssueEnabled: false,
      sortOrder: (activities.value.length || 0) + 1,
      remark: '',
      tiers: [],
      riskRule: defaultRiskRule(),
    })
    addTier()
  }
  dialogVisible.value = true
}

async function handleSave() {
  saving.value = true
  try {
    await api.saveRewardActivity({ ...form })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除活动「${row.activityName}」？`, '提示', { type: 'warning' })
  await api.deleteRewardActivity(row.id)
  ElMessage.success('已删除')
  await loadData()
}

onMounted(loadData)
</script>
