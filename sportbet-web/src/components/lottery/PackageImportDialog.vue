<template>
  <el-dialog
    v-model="visible"
    title="包号粘贴导入"
    width="720px"
    destroy-on-close
    @closed="handleClosed"
  >
    <div class="package-import">
      <p class="package-import__hint">
        每行一注，或使用空格分隔。格式：<code>01,05,12,18,25,33|08</code>
      </p>

      <el-alert
        v-if="parserMode === 'buggy'"
        type="warning"
        :closable="false"
        show-icon
        title="Bug 复现模式已开启"
        description="当前使用错误解析器（for+splice），用于培训对比。提交前请切回「正确解析」。"
        class="package-import__alert"
      />

      <div class="package-import__toolbar">
        <span class="label">解析器</span>
        <el-radio-group v-model="parserMode" size="small" @change="handleParse">
          <el-radio-button value="correct">正确解析</el-radio-button>
          <el-radio-button value="buggy">错误解析（复现 Bug）</el-radio-button>
        </el-radio-group>
      </div>

      <el-input
        v-model="pasteText"
        type="textarea"
        :rows="8"
        placeholder="粘贴号码，例如：&#10;01,05,12,18,25,33|08&#10;02,06,13,19,26,30|09"
        @input="handleParse"
      />

      <div v-if="parseResult" class="package-import__stats">
        <el-tag>总数 {{ parseResult.total }}</el-tag>
        <el-tag type="success">有效 {{ parseResult.validCount }}</el-tag>
        <el-tag type="warning">重复 {{ parseResult.duplicateCount }}</el-tag>
        <el-tag type="info">可导入 {{ parseResult.uniqueCount }}</el-tag>
        <el-tag v-if="parseResult.invalidCount" type="danger">无效 {{ parseResult.invalidCount }}</el-tag>
        <el-tag v-if="parseResult._buggyDropped > 0" type="danger">
          Bug 丢失 {{ parseResult._buggyDropped }} 注
        </el-tag>
      </div>

      <el-table
        v-if="parseResult?.items?.length"
        :data="parseResult.items"
        size="small"
        max-height="260"
        class="package-import__table"
      >
        <el-table-column prop="index" label="#" width="48" />
        <el-table-column prop="raw" label="原始" min-width="180" show-overflow-tooltip />
        <el-table-column prop="normalized" label="规范化" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="!row.valid" type="danger" size="small">无效</el-tag>
            <el-tag v-else-if="row.duplicate" type="warning" size="small">重复</el-tag>
            <el-tag v-else type="success" size="small">有效</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="error" label="说明" min-width="120" show-overflow-tooltip />
      </el-table>

      <el-form label-width="60px" class="package-import__form">
        <el-form-item label="倍数">
          <el-input-number v-model="multiple" :min="1" :max="99" />
        </el-form-item>
        <el-form-item label="金额">
          <strong>{{ formatMoney(estimatedAmount) }}</strong>
          <span class="hint">（{{ parseResult?.uniqueCount || 0 }} 注 × {{ PRICE_PER_BET }} 元 × {{ multiple }} 倍）</span>
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button
        type="primary"
        :loading="submitting"
        :disabled="!canSubmit"
        @click="handleSubmit"
      >
        导入并投注（{{ parseResult?.uniqueCount || 0 }} 注）
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as lotteryApi from '@/api/lottery'
import { PRICE_PER_BET, calcBetAmount } from '@/constants/lottery'
import { parsePackageImport } from '@/utils/lottery/packageImportParser'
import { formatMoney } from '@/utils/format'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  issueNo: { type: String, default: '' },
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val),
})

const pasteText = ref('')
const parserMode = ref('correct')
const parseResult = ref(null)
const multiple = ref(1)
const submitting = ref(false)

const estimatedAmount = computed(() => {
  const count = parseResult.value?.uniqueCount || 0
  return calcBetAmount(count, multiple.value)
})

const canSubmit = computed(() => {
  return Boolean(
    props.issueNo
    && parseResult.value?.uniqueCount > 0
    && parserMode.value === 'correct',
  )
})

watch(
  () => props.modelValue,
  (open) => {
    if (open) {
      handleParse()
    }
  },
)

function handleParse() {
  parseResult.value = parsePackageImport(pasteText.value, parserMode.value)
}

function handleClosed() {
  pasteText.value = ''
  parserMode.value = 'correct'
  parseResult.value = null
  multiple.value = 1
}

async function handleSubmit() {
  if (!canSubmit.value || !parseResult.value) {
    if (parserMode.value === 'buggy') {
      ElMessage.warning('Bug 复现模式下禁止提交，请切换为「正确解析」')
    }
    return
  }
  submitting.value = true
  const batchId = Date.now()
  try {
    const result = await lotteryApi.placeBatchBet({
      lotteryType: 'SSQ',
      issueNo: props.issueNo,
      betNumbersList: parseResult.value.uniqueLines,
      multiple: multiple.value,
      batchId: String(batchId),
    })
    ElMessage.success(`包号投注完成：成功 ${result.success}/${result.total}`)
    visible.value = false
    emit('success', result)
  } catch (err) {
    ElMessage.error(err?.message || '包号投注失败')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped lang="scss">
.package-import {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.package-import__hint {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);

  code {
    padding: 2px 6px;
    border-radius: 4px;
    background: var(--bg-elevated);
  }
}

.package-import__alert {
  margin-bottom: 4px;
}

.package-import__toolbar {
  display: flex;
  align-items: center;
  gap: 12px;

  .label {
    font-size: 13px;
    color: var(--text-secondary);
  }
}

.package-import__stats {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.package-import__form {
  margin-top: 4px;

  .hint {
    margin-left: 8px;
    font-size: 12px;
    color: var(--text-secondary);
  }
}
</style>
