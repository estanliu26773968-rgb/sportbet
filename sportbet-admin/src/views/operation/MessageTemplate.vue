<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">消息模板</h2>
      <p class="page-desc" v-pre>配置消息模板，支持变量 {{username}} {{amount}} {{orderNo}} {{time}}</p>
    </div>

    <div class="page-card">
      <div class="toolbar">
        <h3>模板列表</h3>
        <el-button v-if="canWrite" type="primary" @click="openDialog()">新增模板</el-button>
      </div>
      <el-table v-loading="loading" :data="templates" stripe border>
        <el-table-column prop="templateCode" label="编码" width="160" />
        <el-table-column prop="templateName" label="名称" width="140" />
        <el-table-column prop="messageTypeLabel" label="类型" width="100" />
        <el-table-column prop="titleTemplate" label="标题模板" min-width="180" show-overflow-tooltip />
        <el-table-column prop="contentTemplate" label="内容模板" min-width="240" show-overflow-tooltip />
        <el-table-column prop="defaultChannel" label="通道" width="90" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column v-if="canWrite" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑模板' : '新增模板'" width="640px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="编码"><el-input v-model="form.templateCode" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="form.templateName" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.messageType" style="width:100%">
            <el-option v-for="t in messageTypes" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题模板"><el-input v-model="form.titleTemplate" /></el-form-item>
        <el-form-item label="内容模板"><el-input v-model="form.contentTemplate" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="默认通道">
          <el-select v-model="form.defaultChannel" style="width:100%">
            <el-option label="站内信" value="INBOX" />
            <el-option label="WebSocket" value="WEBSOCKET" />
            <el-option label="APP Push" value="PUSH" />
            <el-option label="邮件" value="EMAIL" />
            <el-option label="短信" value="SMS" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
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
import { deleteMessageTemplate, listMessageTemplates, saveMessageTemplate } from '@/api/message'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const canWrite = computed(() => userStore.canWrite)
const loading = ref(false)
const saving = ref(false)
const templates = ref([])
const dialogVisible = ref(false)
const form = reactive({
  id: null, templateCode: '', templateName: '', messageType: 'SYSTEM',
  titleTemplate: '', contentTemplate: '', defaultChannel: 'INBOX', status: 1, remark: '',
})

const messageTypes = [
  { value: 'SYSTEM', label: '系统公告' },
  { value: 'FINANCE', label: '资金通知' },
  { value: 'BET', label: '投注通知' },
  { value: 'PROMOTION', label: '活动通知' },
  { value: 'AGENT', label: '佣金通知' },
  { value: 'VIP', label: 'VIP通知' },
  { value: 'RISK', label: '风控通知' },
]

async function loadData() {
  loading.value = true
  try {
    const res = await listMessageTemplates()
    templates.value = res.data?.data ?? res.data ?? []
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, row)
  } else {
    Object.assign(form, {
      id: null, templateCode: '', templateName: '', messageType: 'SYSTEM',
      titleTemplate: '', contentTemplate: '', defaultChannel: 'INBOX', status: 1, remark: '',
    })
  }
  dialogVisible.value = true
}

async function handleSave() {
  saving.value = true
  try {
    await saveMessageTemplate({ ...form })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm('确认删除该模板？', '提示', { type: 'warning' })
  await deleteMessageTemplate(row.id)
  ElMessage.success('已删除')
  loadData()
}

onMounted(loadData)
</script>
