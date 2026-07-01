<template>
  <article class="activity-card">
    <div class="activity-card__header">
      <div>
        <h3>{{ activity.activityName }}</h3>
        <p>{{ activity.description || sectionDesc }}</p>
      </div>
      <el-tag size="small" :type="activity.joined ? 'success' : 'info'">
        {{ activity.joined ? '已报名' : activity.statusDesc || '进行中' }}
      </el-tag>
    </div>

    <div class="activity-card__meta">
      <span>{{ activity.activityTypeDesc || typeLabel }}</span>
      <span v-if="activity.targetProgress">
        进度 {{ formatMoney(activity.currentProgress) }} / {{ formatMoney(activity.targetProgress) }}
      </span>
    </div>

    <div class="activity-card__actions">
      <el-button v-if="!activity.joined" type="primary" :loading="joining" @click="$emit('signup', activity)">
        立即报名
      </el-button>
      <el-button v-else :loading="claiming" @click="$emit('claim', activity)">领取奖励</el-button>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { getActivityTypeLabel } from '@/constants/activity'
import { formatMoney } from '@/utils/format'

const props = defineProps({
  activity: {
    type: Object,
    required: true,
  },
  sectionDesc: {
    type: String,
    default: '',
  },
  joining: {
    type: Boolean,
    default: false,
  },
  claiming: {
    type: Boolean,
    default: false,
  },
})

defineEmits(['signup', 'claim'])

const typeLabel = computed(() => getActivityTypeLabel(props.activity.activityType))
</script>

<style scoped lang="scss">
.activity-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 2px);
}

.activity-card__header {
  display: flex;
  justify-content: space-between;
  gap: 12px;

  h3 {
    margin: 0 0 6px;
    font-size: 16px;
    color: var(--text-primary);
  }

  p {
    margin: 0;
    font-size: 13px;
    color: var(--text-secondary);
    line-height: 1.5;
  }
}

.activity-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  font-size: 12px;
  color: var(--text-secondary);
}

.activity-card__actions {
  display: flex;
  gap: 8px;
}
</style>
