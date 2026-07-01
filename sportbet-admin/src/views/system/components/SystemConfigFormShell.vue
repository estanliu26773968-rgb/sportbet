<template>
  <div v-loading="loading">
    <el-alert
      v-if="detail && !detail.fromDatabase"
      type="info"
      :closable="false"
      show-icon
      title="当前展示为应用默认配置，保存后将写入 system_config 表。"
      class="info-alert"
    />

    <el-descriptions v-if="detail" :column="2" border class="config-card">
      <el-descriptions-item label="配置项">{{ title }}</el-descriptions-item>
      <el-descriptions-item label="来源">
        {{ detail.fromDatabase ? '数据库' : '默认值' }}
      </el-descriptions-item>
      <el-descriptions-item label="说明" :span="2">{{ detail.description || '—' }}</el-descriptions-item>
      <el-descriptions-item label="更新时间" :span="2">
        {{ detail.updatedAt ? formatDateTime(detail.updatedAt) : '—' }}
      </el-descriptions-item>
    </el-descriptions>

    <el-alert
      v-if="!userStore.canWrite"
      type="info"
      :closable="false"
      show-icon
      title="当前角色仅可查看，修改配置需 ADMIN 或 OPERATOR 权限。"
      class="info-alert"
    />

    <slot :readonly="!userStore.canWrite" :submitting="submitting" :save="handleSave" :reset="resetForm" />
  </div>
</template>

<script setup>
import { formatDateTime } from '@/utils/format'

defineProps({
  title: {
    type: String,
    required: true,
  },
  loading: {
    type: Boolean,
    default: false,
  },
  submitting: {
    type: Boolean,
    default: false,
  },
  detail: {
    type: Object,
    default: null,
  },
  userStore: {
    type: Object,
    required: true,
  },
  handleSave: {
    type: Function,
    required: true,
  },
  resetForm: {
    type: Function,
    required: true,
  },
})
</script>

<style scoped lang="scss">
.config-card {
  margin-bottom: 16px;
}
.info-alert {
  margin-bottom: 16px;
}
</style>
