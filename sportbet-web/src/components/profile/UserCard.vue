<template>
  <section v-loading="loading" class="profile-card user-card">
    <div class="card-header">
      <h2 class="card-title">用户资料</h2>
    </div>

    <div class="user-card__body">
      <div class="user-card__avatar-wrap">
        <StaticImage
          v-if="profile?.avatarUrl"
          :src="profile.avatarUrl"
          fallback="avatar"
          alt=""
          class="user-card__avatar"
        />
        <el-avatar v-else :size="72" class="user-card__avatar-fallback">
          {{ avatarFallback }}
        </el-avatar>
      </div>

      <dl class="info-list">
        <div class="info-row">
          <dt>用户名</dt>
          <dd>{{ profile?.username || '—' }}</dd>
        </div>
        <div class="info-row">
          <dt>用户 ID</dt>
          <dd>{{ profile?.userId ?? '—' }}</dd>
        </div>
        <div class="info-row">
          <dt>角色</dt>
          <dd>
            <el-tag size="small" effect="dark">{{ roleLabel }}</el-tag>
          </dd>
        </div>
        <div class="info-row">
          <dt>昵称</dt>
          <dd>{{ profile?.nickname || '—' }}</dd>
        </div>
        <div class="info-row">
          <dt>注册时间</dt>
          <dd>{{ formatTime(profile?.createdAt) }}</dd>
        </div>
        <div class="info-row">
          <dt>邀请码</dt>
          <dd>{{ userInfo?.inviteCode || '—' }}</dd>
        </div>
      </dl>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import dayjs from 'dayjs'
import StaticImage from '@/components/StaticImage.vue'
import { getRoleLabel } from '@/utils/userLabels'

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

const avatarFallback = computed(() => {
  const name = props.profile?.nickname || props.profile?.username || '?'
  return name.charAt(0).toUpperCase()
})

const roleLabel = computed(() => getRoleLabel(props.profile?.role))

function formatTime(value) {
  if (!value) return '—'
  return dayjs(value).format('YYYY-MM-DD HH:mm:ss')
}
</script>

<style scoped lang="scss">
.user-card__body {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.user-card__avatar-wrap {
  flex-shrink: 0;
}

.user-card__avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
}

.user-card__avatar-fallback {
  background: var(--bg-elevated);
  color: var(--color-success);
  font-weight: 700;
}

.info-list {
  flex: 1;
  min-width: 0;
  margin: 0;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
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
    margin: 0;
    font-size: 14px;
    color: var(--text-primary);
    text-align: right;
    word-break: break-all;
  }
}

@media (max-width: 640px) {
  .user-card__body {
    flex-direction: column;
    align-items: center;
  }

  .info-list {
    width: 100%;
  }
}
</style>
