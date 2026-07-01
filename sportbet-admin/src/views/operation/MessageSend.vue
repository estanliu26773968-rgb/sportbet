<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">发送消息</h2>
      <p class="page-desc">支持单用户、批量、全体、按标签（VIP/代理/风控）发送</p>
    </div>

    <div class="page-card">
      <el-form :model="form" label-width="110px" style="max-width:720px">
        <el-form-item label="消息模板">
          <el-select v-model="form.templateId" clearable placeholder="可选模板" style="width:100%" @change="onTemplateChange">
            <el-option v-for="t in templates" :key="t.id" :label="`${t.templateName} (${t.templateCode})`" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="消息类型">
          <el-select v-model="form.messageType" style="width:100%">
            <el-option v-for="t in messageTypes" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="form.title" placeholder="不填则使用模板标题" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="form.content" type="textarea" :rows="4" placeholder="不填则使用模板内容" /></el-form-item>
        <el-form-item label="发送对象">
          <el-radio-group v-model="form.targetType">
            <el-radio value="SINGLE">单用户</el-radio>
            <el-radio value="BATCH">批量用户</el-radio>
            <el-radio value="ALL">全体用户</el-radio>
            <el-radio value="TAG">按标签</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.targetType === 'SINGLE'" label="用户ID">
          <el-input v-model="singleUserId" placeholder="输入用户ID" />
        </el-form-item>
        <el-form-item v-if="form.targetType === 'BATCH'" label="用户ID列表">
          <el-input v-model="batchUserIds" type="textarea" :rows="3" placeholder="逗号分隔，如 10001,10002" />
        </el-form-item>
        <el-form-item v-if="form.targetType === 'TAG'" label="用户标签">
          <el-select v-model="form.targetTag" style="width:100%">
            <el-option label="VIP用户" value="VIP" />
            <el-option label="代理用户" value="AGENT" />
            <el-option label="风控用户" value="RISK" />
          </el-select>
        </el-form-item>
        <el-form-item label="变量-用户名"><el-input v-model="vars.username" /></el-form-item>
        <el-form-item label="变量-金额"><el-input v-model="vars.amount" /></el-form-item>
        <el-form-item label="变量-订单号"><el-input v-model="vars.orderNo" /></el-form-item>
        <el-form-item label="变量-时间"><el-input v-model="vars.time" placeholder="留空自动填充" /></el-form-item>
        <el-form-item label="定时发送">
          <el-date-picker v-model="form.scheduledAt" type="datetime" placeholder="留空立即发送" style="width:100%" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-input-number v-model="form.priority" :min="0" :max="10" />
          <span class="hint">≥5 或资金/风控类消息将弹窗提醒</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="sending" @click="handleSend">发送</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card" style="margin-top:16px">
      <h3>最近发送记录</h3>
      <el-table v-loading="loading" :data="messages" stripe border>
        <el-table-column prop="messageNo" label="消息编号" width="180" />
        <el-table-column prop="messageTypeLabel" label="类型" width="100" />
        <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
        <el-table-column prop="targetType" label="对象" width="80" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column prop="createTime" label="创建时间" width="170" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listMessageTemplates, listMessages, sendMessage } from '@/api/message'

const templates = ref([])
const messages = ref([])
const loading = ref(false)
const sending = ref(false)
const singleUserId = ref('')
const batchUserIds = ref('')
const vars = reactive({ username: '', amount: '', orderNo: '', time: '' })
const form = reactive({
  templateId: null, messageType: 'SYSTEM', title: '', content: '',
  targetType: 'SINGLE', targetTag: '', scheduledAt: null, priority: 0,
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

function onTemplateChange(id) {
  const tpl = templates.value.find(t => t.id === id)
  if (tpl) {
    form.messageType = tpl.messageType
    form.title = tpl.titleTemplate
    form.content = tpl.contentTemplate
  }
}

function buildPayload() {
  const payload = { ...form, variables: { ...vars } }
  if (form.targetType === 'SINGLE' && singleUserId.value) {
    payload.userIds = [Number(singleUserId.value)]
  }
  if (form.targetType === 'BATCH' && batchUserIds.value) {
    payload.userIds = batchUserIds.value.split(',').map(s => Number(s.trim())).filter(Boolean)
  }
  return payload
}

async function handleSend() {
  sending.value = true
  try {
    await sendMessage(buildPayload())
    ElMessage.success('消息已提交发送')
    loadMessages()
  } finally {
    sending.value = false
  }
}

async function loadMessages() {
  loading.value = true
  try {
    const res = await listMessages({ page: 1, pageSize: 10 })
    const data = res.data?.data ?? res.data
    messages.value = data?.list ?? data?.records ?? []
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  const res = await listMessageTemplates()
  templates.value = res.data?.data ?? res.data ?? []
  loadMessages()
})
</script>

<style scoped>
.hint { margin-left: 12px; color: var(--el-text-color-secondary); font-size: 12px; }
</style>
