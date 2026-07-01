<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">VIP配置</h2>
      <p class="page-desc">配置VIP等级、成长值规则、礼金与权益</p>
    </div>

    <div class="page-card" style="margin-bottom:16px">
      <div class="toolbar">
        <h3>成长值规则</h3>
      </div>
      <el-table v-loading="loading" :data="growthConfigs" stripe border>
        <el-table-column prop="sourceName" label="来源" width="120" />
        <el-table-column prop="ruleDesc" label="规则" min-width="200" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column v-if="canWrite" label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openGrowthDialog(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="page-card">
      <div class="toolbar">
        <h3>VIP等级</h3>
        <el-button v-if="canWrite" type="primary" @click="openLevelDialog()">新增等级</el-button>
      </div>
      <el-table v-loading="loading" :data="levels" stripe border>
        <el-table-column prop="levelCode" label="等级" width="80" />
        <el-table-column prop="levelName" label="名称" width="100" />
        <el-table-column prop="requiredGrowth" label="成长值" width="100" align="right" />
        <el-table-column prop="upgradeBonus" label="升级礼金" width="90" align="right" />
        <el-table-column prop="weeklyBonus" label="周礼金" width="80" align="right" />
        <el-table-column prop="monthlyBonus" label="月礼金" width="80" align="right" />
        <el-table-column prop="birthdayBonus" label="生日礼金" width="90" align="right" />
        <el-table-column prop="rebateBonusRate" label="返水加成" width="90" align="right" />
        <el-table-column prop="dedicatedCsEnabled" label="专属客服" width="90">
          <template #default="{ row }">{{ row.dedicatedCsEnabled ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column v-if="canWrite" label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openLevelDialog(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="levelDialog" :title="levelForm.id ? '编辑等级' : '新增等级'" width="600px">
      <el-form :model="levelForm" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="编码"><el-input v-model="levelForm.levelCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="名称"><el-input v-model="levelForm.levelName" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="排序"><el-input-number v-model="levelForm.levelRank" :min="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="成长值"><el-input-number v-model="levelForm.requiredGrowth" :min="0" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="升级礼金"><el-input-number v-model="levelForm.upgradeBonus" :min="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="周礼金"><el-input-number v-model="levelForm.weeklyBonus" :min="0" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="月礼金"><el-input-number v-model="levelForm.monthlyBonus" :min="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="生日礼金"><el-input-number v-model="levelForm.birthdayBonus" :min="0" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="救援金"><el-input-number v-model="levelForm.rescueBonus" :min="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="返水加成"><el-input-number v-model="levelForm.rebateBonusRate" :min="0" :max="1" :step="0.001" :precision="4" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="提现次数"><el-input-number v-model="levelForm.withdrawCountDaily" :min="1" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="提现额度"><el-input-number v-model="levelForm.withdrawAmountLimit" :min="0" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="专属客服"><el-switch v-model="levelForm.dedicatedCs" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="活动资格"><el-switch v-model="levelForm.activityEligible" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="权益描述"><el-input v-model="levelForm.privilegeDesc" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="levelDialog = false">取消</el-button>
        <el-button type="primary" @click="saveLevel">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="growthDialog" title="编辑成长值规则" width="480px">
      <el-form :model="growthForm" label-width="100px">
        <el-form-item label="来源">
          <el-select v-model="growthForm.sourceType" style="width:100%">
            <el-option v-for="o in VIP_GROWTH_SOURCES" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="growthForm.sourceName" /></el-form-item>
        <el-form-item label="每多少元"><el-input-number v-model="growthForm.amountPerUnit" :min="1" /></el-form-item>
        <el-form-item label="获得成长值"><el-input-number v-model="growthForm.growthPerUnit" :min="0" :step="0.1" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="growthDialog = false">取消</el-button>
        <el-button type="primary" @click="saveGrowth">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as api from '@/api/vip'
import { VIP_GROWTH_SOURCES } from '@/constants/vip'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const loading = ref(false)
const levels = ref([])
const growthConfigs = ref([])
const levelDialog = ref(false)
const growthDialog = ref(false)

const levelForm = reactive({
  id: null, levelCode: '', levelName: '', levelRank: 0, requiredGrowth: 0,
  upgradeBonus: 0, weeklyBonus: 0, monthlyBonus: 0, birthdayBonus: 0, rescueBonus: 0,
  withdrawCountDaily: 3, withdrawAmountLimit: 50000, dedicatedCs: 0, activityEligible: 1,
  rebateBonusRate: 0, privilegeDesc: '', status: 'ENABLED', sortOrder: 0,
})

const growthForm = reactive({
  id: null, sourceType: 'RECHARGE', sourceName: '', amountPerUnit: 100, growthPerUnit: 1, status: 'ENABLED',
})

async function loadData() {
  loading.value = true
  try {
    const [levelRes, growthRes] = await Promise.all([api.listVipLevels(), api.listVipGrowthConfigs()])
    levels.value = levelRes.data.data ?? []
    growthConfigs.value = growthRes.data.data ?? []
  } finally { loading.value = false }
}

function openLevelDialog(row) {
  if (row) Object.assign(levelForm, row, { dedicatedCs: row.dedicatedCs ?? 0 })
  else Object.assign(levelForm, {
    id: null, levelCode: '', levelName: '', levelRank: 0, requiredGrowth: 0,
    upgradeBonus: 0, weeklyBonus: 0, monthlyBonus: 0, birthdayBonus: 0, rescueBonus: 0,
    withdrawCountDaily: 3, withdrawAmountLimit: 50000, dedicatedCs: 0, activityEligible: 1,
    rebateBonusRate: 0, privilegeDesc: '', status: 'ENABLED', sortOrder: 0,
  })
  levelDialog.value = true
}

function openGrowthDialog(row) {
  Object.assign(growthForm, row)
  growthDialog.value = true
}

async function saveLevel() {
  await api.saveVipLevel(levelForm)
  ElMessage.success('保存成功')
  levelDialog.value = false
  loadData()
}

async function saveGrowth() {
  await api.saveVipGrowthConfig(growthForm)
  ElMessage.success('保存成功')
  growthDialog.value = false
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
</style>
