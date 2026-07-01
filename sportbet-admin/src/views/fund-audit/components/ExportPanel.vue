<template>
  <div class="export-panel">
    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="支持导出用户资金总览、账变流水、对账结果。CSV 可直接打开；Excel 格式为 UTF-8 CSV，可用 Excel 打开。"
      class="info-alert"
    />

    <el-form :model="form" label-width="100px" class="export-form" @submit.prevent>
      <el-form-item label="导出类型" required>
        <el-select v-model="form.exportType" style="width: 280px">
          <el-option
            v-for="item in FUND_EXPORT_TYPE_OPTIONS"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>

      <template v-if="form.exportType === FUND_EXPORT_TYPE.OVERVIEW">
        <el-form-item label="用户ID">
          <el-input v-model="form.userId" placeholder="可选" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="可选" clearable style="width: 200px" />
        </el-form-item>
      </template>

      <template v-if="form.exportType === FUND_EXPORT_TYPE.LEDGER">
        <el-form-item label="用户ID">
          <el-input v-model="form.userId" placeholder="可选" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="订单号">
          <el-input v-model="form.bizOrderNo" placeholder="可选" clearable style="width: 240px" />
        </el-form-item>
        <el-form-item label="账变类型">
          <el-select v-model="form.bizCategory" placeholder="可选" clearable style="width: 200px">
            <el-option
              v-for="item in FUND_BIZ_CATEGORY_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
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
      </template>

      <template v-if="form.exportType === FUND_EXPORT_TYPE.RECONCILE">
        <el-form-item label="用户ID">
          <el-input v-model="form.userId" placeholder="可选" clearable style="width: 200px" />
        </el-form-item>
        <el-form-item label="账户类型">
          <el-select v-model="form.accountType" placeholder="可选" clearable style="width: 200px">
            <el-option
              v-for="item in ACCOUNT_TYPE_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="对账结果">
          <el-select v-model="form.consistent" placeholder="可选" clearable style="width: 200px">
            <el-option label="正常" :value="true" />
            <el-option label="异常" :value="false" />
          </el-select>
        </el-form-item>
      </template>

      <el-form-item>
        <el-button type="primary" :loading="exporting" @click="handleExport('csv')">
          <el-icon class="btn-icon"><Download /></el-icon>
          导出 CSV
        </el-button>
        <el-button :loading="exporting" @click="handleExport('excel')">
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
import * as fundAuditApi from '@/api/fundAudit'
import {
  FUND_BIZ_CATEGORY_OPTIONS,
  FUND_EXPORT_TYPE,
  FUND_EXPORT_TYPE_OPTIONS,
  buildFundLedgerParams,
  downloadBlob,
} from '@/constants/fundAudit'
import { ACCOUNT_TYPE_OPTIONS } from '@/constants/ledgerBizType'

const exporting = ref(false)
const timeRange = ref(null)
const form = reactive({
  exportType: FUND_EXPORT_TYPE.OVERVIEW,
  userId: '',
  username: '',
  bizOrderNo: '',
  bizCategory: '',
  accountType: '',
  consistent: '',
})

function buildExportParams(format) {
  const params = {
    exportType: form.exportType,
    format,
  }
  if (form.exportType === FUND_EXPORT_TYPE.OVERVIEW) {
    if (form.userId) params.userId = Number(form.userId)
    if (form.username) params.username = form.username.trim()
  }
  if (form.exportType === FUND_EXPORT_TYPE.LEDGER) {
    Object.assign(
      params,
      buildFundLedgerParams(
        {
          userId: form.userId,
          bizCategory: form.bizCategory,
          bizOrderNo: form.bizOrderNo,
        },
        timeRange.value,
      ),
    )
  }
  if (form.exportType === FUND_EXPORT_TYPE.RECONCILE) {
    if (form.userId) params.userId = Number(form.userId)
    if (form.accountType) params.accountType = form.accountType
    if (form.consistent !== '' && form.consistent != null) {
      params.consistent = form.consistent
    }
  }
  return params
}

async function handleExport(format) {
  exporting.value = true
  try {
    const params = buildExportParams(format)
    const res = await fundAuditApi.exportFundAudit(params)
    const disposition = res.headers['content-disposition'] || ''
    const match = disposition.match(/filename="?([^"]+)"?/)
    const filename = match?.[1] || `fund_audit_${form.exportType.toLowerCase()}.csv`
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
  max-width: 720px;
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
