<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">推荐鼓励金配置</h2>
      <p class="page-desc">运营可自由配置多档位奖励规则，前台自动同步展示</p>
    </div>
    <div class="page-card">
      <div class="toolbar">
        <el-button v-if="canWrite" type="primary" @click="openDialog()">新增档位</el-button>
      </div>
      <el-table v-loading="loading" :data="configs" stripe border>
        <el-table-column prop="sortOrder" label="排序" width="70" align="center" />
        <el-table-column prop="levelName" label="档位名称" width="100" />
        <el-table-column prop="requiredReferrals" label="推荐人数" width="90" align="center" />
        <el-table-column prop="requiredTurnover" label="单人流水" width="100" align="right" />
        <el-table-column prop="rewardAmount" label="奖励金额" width="100" align="right" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column prop="startTime" label="开始时间" min-width="160" />
        <el-table-column prop="endTime" label="结束时间" min-width="160" />
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column v-if="canWrite" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="isAdmin" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑档位' : '新增档位'" width="520px" destroy-on-close>
      <el-form :model="form" label-width="110px">
        <el-form-item label="档位名称" required>
          <el-input v-model="form.levelName" placeholder="如：档位1" />
        </el-form-item>
        <el-form-item label="推荐人数" required>
          <el-input-number v-model="form.requiredReferrals" :min="1" />
        </el-form-item>
        <el-form-item label="单人流水" required>
          <el-input-number v-model="form.requiredTurnover" :min="1" :precision="2" />
        </el-form-item>
        <el-form-item label="奖励金额" required>
          <el-input-number v-model="form.rewardAmount" :min="1" :precision="2" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="o in PROMOTION_REWARD_CONFIG_STATUS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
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
import { PROMOTION_REWARD_CONFIG_STATUS } from '@/constants/promotionReward'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const isAdmin = computed(() => userStore.role?.toUpperCase() === 'ADMIN')

const loading = ref(false)
const saving = ref(false)
const configs = ref([])
const dialogVisible = ref(false)
const form = reactive({
  id: null,
  levelName: '',
  requiredReferrals: 3,
  requiredTurnover: 300,
  rewardAmount: 50,
  sortOrder: 1,
  status: 'ENABLED',
  startTime: '',
  endTime: '',
  remark: '',
})

async function loadData() {
  loading.value = true
  try {
    const res = await api.listRewardConfigs()
    configs.value = res.data.data ?? []
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      levelName: row.levelName,
      requiredReferrals: row.requiredReferrals,
      requiredTurnover: Number(row.requiredTurnover),
      rewardAmount: Number(row.rewardAmount),
      sortOrder: row.sortOrder,
      status: row.status,
      startTime: row.startTime || '',
      endTime: row.endTime || '',
      remark: row.remark || '',
    })
  } else {
    Object.assign(form, {
      id: null,
      levelName: '',
      requiredReferrals: 3,
      requiredTurnover: 300,
      rewardAmount: 50,
      sortOrder: (configs.value.length || 0) + 1,
      status: 'ENABLED',
      startTime: '',
      endTime: '',
      remark: '',
    })
  }
  dialogVisible.value = true
}

async function handleSave() {
  saving.value = true
  try {
    await api.saveRewardConfig({ ...form })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确认删除档位「${row.levelName}」？`, '提示', { type: 'warning' })
  await api.deleteRewardConfig(row.id)
  ElMessage.success('已删除')
  await loadData()
}

onMounted(loadData)
</script>
