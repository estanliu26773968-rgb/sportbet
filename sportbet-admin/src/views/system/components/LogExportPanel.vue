<template>
  <div class="export-panel">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="支持导出管理员登录、操作、资金、审核四类日志，文件为 CSV 格式，可直接用 Excel 打开。"
      class="info-alert"
    />

    <el-form :model="form" label-width="100px" class="export-form" @submit.prevent>
      <el-form-item label="日志类型" required>
        <el-select v-model="form.logType" style="width: 280px">
          <el-option v-for="item in AUDIT_LOG_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="时间范围">
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始"
          end-placeholder="结束"
          value-format="YYYY-MM-DDTHH:mm:ss"
          style="width: 360px"
        />
      </el-form-item>
      <el-form-item label="用户ID">
        <el-input v-model="form.userId" placeholder="可选" clearable style="width: 200px" />
      </el-form-item>
      <el-form-item label="操作人">
        <el-input v-model="form.operatorName" placeholder="可选" clearable style="width: 200px" />
      </el-form-item>
      <el-form-item label="模块">
        <el-select v-model="form.module" placeholder="可选" clearable style="width: 200px">
          <el-option v-for="item in OPERATION_MODULE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="exporting" @click="handleExport">
          <el-icon class="btn-icon"><Download /></el-icon>
          导出 Excel
        </el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as auditApi from '@/api/audit'
import {
  AUDIT_LOG_TYPE,
  AUDIT_LOG_TYPE_OPTIONS,
  OPERATION_MODULE_OPTIONS,
  buildAuditLogParams,
  createAuditLogQuery,
  downloadBlob,
} from '@/constants/auditLog'

const exporting = ref(false)
const timeRange = ref(null)
const form = reactive({
  logType: AUDIT_LOG_TYPE.ADMIN_LOGIN,
  userId: '',
  operatorName: '',
  module: '',
})

async function handleExport() {
  exporting.value = true
  try {
    const query = createAuditLogQuery()
    query.userId = form.userId
    query.operatorName = form.operatorName
    query.module = form.module
    const params = {
      logType: form.logType,
      ...buildAuditLogParams(query, timeRange.value),
    }
    delete params.pageNum
    delete params.pageSize
    const res = await auditApi.exportAuditLogs(params)
    const disposition = res.headers['content-disposition'] || ''
    const match = disposition.match(/filename="?([^"]+)"?/)
    const filename = match?.[1] || `audit_${form.logType.toLowerCase()}.csv`
    downloadBlob(res.data, filename)
    ElMessage.success('导出成功')
  } catch (error) {
    ElMessage.error(error?.message || '导出失败')
  } finally {
    exporting.value = false
  }
}
</script>

<style scoped lang="scss">
.export-panel {
  max-width: 640px;
}
.info-alert {
  margin-bottom: 20px;
}
.export-form {
  margin-top: 8px;
}
.btn-icon {
  margin-right: 4px;
}
</style>
