<template>
  <section v-loading="loading" class="profile-card security-card">
    <div class="card-header">
      <h2 class="card-title">安全中心</h2>
    </div>

    <dl class="info-list">
      <div class="info-row">
        <dt>手机</dt>
        <dd>
          <span class="info-value">{{ profile?.phone || '—' }}</span>
          <el-tag :type="phoneBound ? 'success' : 'info'" size="small" effect="dark">
            {{ phoneBindLabel }}
          </el-tag>
        </dd>
      </div>
      <div class="info-row">
        <dt>邮箱</dt>
        <dd>
          <span class="info-value">{{ profile?.email || '—' }}</span>
          <el-tag :type="emailBound ? 'success' : 'info'" size="small" effect="dark">
            {{ emailBindLabel }}
          </el-tag>
        </dd>
      </div>
      <div class="info-row">
        <dt>KYC 认证</dt>
        <dd>
          <el-tag :type="kycTagType" size="small" effect="dark">{{ kycLabel }}</el-tag>
        </dd>
      </div>
      <div v-if="userInfo?.lastLoginAt" class="info-row">
        <dt>最近登录</dt>
        <dd>{{ formatTime(userInfo.lastLoginAt) }}</dd>
      </div>
    </dl>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import dayjs from 'dayjs'
import { getBindLabel, getKycLabel, getKycTagType } from '@/utils/userLabels'

const props = defineProps({
  profile: {
    type: Object,
    default: null,
  },
  userInfo: {
    type: Object,
    default: null,
  },
  loading: {
    type: Boolean,
    default: false,
  },
})

const phoneBound = computed(() => Boolean(props.profile?.phone))
const emailBound = computed(() => Boolean(props.profile?.email))
const phoneBindLabel = computed(() => getBindLabel(props.profile?.phone))
const emailBindLabel = computed(() => getBindLabel(props.profile?.email))
const kycLabel = computed(() => getKycLabel(props.profile?.kycStatus))
const kycTagType = computed(() => getKycTagType(props.profile?.kycStatus))

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}
</script>

<style scoped lang="scss">
.info-list {
  margin: 0;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);

  &:last-child {
    border-bottom: none;
  }

  dt {
    margin: 0;
    font-size: 13px;
    color: var(--text-secondary);
    white-space: nowrap;
  }

  dd {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    flex-wrap: wrap;
    gap: 8px;
    margin: 0;
    font-size: 14px;
    color: var(--text-primary);
    text-align: right;
  }
}

.info-value {
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
