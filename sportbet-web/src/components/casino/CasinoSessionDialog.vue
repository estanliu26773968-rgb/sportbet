<template>
  <el-dialog
    v-model="visible"
    :title="table?.tableName || '进入桌台'"
    width="480px"
    destroy-on-close
    @closed="handleClosed"
  >
    <div v-if="session" class="session-info">
      <div class="session-row">
        <span>会话编号</span>
        <strong>{{ session.sessionNo }}</strong>
      </div>
      <div class="session-row">
        <span>游戏类型</span>
        <strong>{{ gameTypeLabel }}</strong>
      </div>
      <div class="session-row">
        <span>当前局号</span>
        <strong>{{ session.currentRoundNo || '—' }}</strong>
      </div>
      <div class="session-row">
        <span>局状态</span>
        <strong>{{ session.roundStatus || '—' }}</strong>
      </div>
      <div class="session-row">
        <span>会话过期</span>
        <strong>{{ formatDateTime(session.expiredAt) }}</strong>
      </div>
    </div>

    <DevPanel
      title="完整游戏界面开发中"
      description="会话已通过 OpenAPI 创建。下注与路局展示将在后续版本接入。"
    />

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button type="primary" @click="goOrders">查看注单</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import DevPanel from '@/components/casino/DevPanel.vue'
import { getGameTypeLabel } from '@/constants/casino'
import { formatDateTime } from '@/utils/format'

const props = defineProps({
  modelValue: Boolean,
  table: Object,
  session: Object,
})

const emit = defineEmits(['update:modelValue'])

const router = useRouter()
const visible = ref(false)

watch(
  () => props.modelValue,
  (value) => {
    visible.value = value
  },
  { immediate: true },
)

watch(visible, (value) => {
  emit('update:modelValue', value)
})

const gameTypeLabel = computed(() => getGameTypeLabel(props.session?.gameType || props.table?.gameType))

function goOrders() {
  visible.value = false
  router.push('/orders')
}

function handleClosed() {
  emit('update:modelValue', false)
}
</script>

<style scoped lang="scss">
.session-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;
  padding: 14px;
  border-radius: var(--border-radius);
  background: var(--bg-elevated);
}

.session-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  color: var(--text-secondary);

  strong {
    color: var(--text-primary);
    font-weight: 600;
  }
}
</style>
