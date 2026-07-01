<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">日志审计</h2>
    </div>
    <div class="page-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="管理员登录日志" name="admin-login">
          <AdminLoginLogPanel />
        </el-tab-pane>
        <el-tab-pane label="操作日志" name="operation">
          <OperationLogPanel />
        </el-tab-pane>
        <el-tab-pane label="资金日志" name="fund">
          <FundLogPanel />
        </el-tab-pane>
        <el-tab-pane label="审核日志" name="audit">
          <AuditRecordPanel />
        </el-tab-pane>
        <el-tab-pane label="导出Excel" name="export">
          <LogExportPanel />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import AdminLoginLogPanel from '@/views/system/components/AdminLoginLogPanel.vue'
import AuditRecordPanel from '@/views/system/components/AuditRecordPanel.vue'
import FundLogPanel from '@/views/system/components/FundLogPanel.vue'
import LogExportPanel from '@/views/system/components/LogExportPanel.vue'
import OperationLogPanel from '@/views/system/components/OperationLogPanel.vue'

const activeTab = ref('admin-login')
</script>

<style scoped lang="scss">
:deep(.el-tabs__content) {
  padding-top: 8px;
}
</style>
