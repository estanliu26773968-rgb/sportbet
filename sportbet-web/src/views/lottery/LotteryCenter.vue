<template>
  <div class="lottery-page">
    <header class="page-header">
      <h1 class="page-title">彩票中心</h1>
      <p class="page-desc">双色球选号投注与追号，数据来自 OpenAPI 真实接口</p>
    </header>

    <div class="lottery-layout">
      <aside v-loading="issueLoading" class="issue-card">
        <div class="issue-card__badge">{{ issue?.lotteryTypeDesc || '双色球' }}</div>
        <h2 class="issue-card__no">第 {{ issue?.issueNo || '—' }} 期</h2>
        <div v-if="issueLoadError" class="issue-card__error">
          <p>{{ issueLoadError }}</p>
          <el-button size="small" type="primary" plain @click="loadIssue">重新加载期号</el-button>
        </div>
        <div class="issue-card__meta">
          <div><span>销售截止</span><strong>{{ formatDateTime(issue?.saleEnd) }}</strong></div>
          <div><span>开奖时间</span><strong>{{ formatDateTime(issue?.drawTime) }}</strong></div>
          <div><span>期号状态</span><strong>{{ issue?.statusDesc || '—' }}</strong></div>
        </div>
        <div v-if="issue?.drawNumbers" class="issue-card__draw">
          上期开奖：{{ issue.drawNumbers }}
        </div>
        <router-link class="issue-card__link" to="/orders?tab=lottery">查看我的彩票注单 →</router-link>
      </aside>

      <section class="bet-card">
        <el-tabs v-model="betMode">
          <el-tab-pane label="普通投注" name="bet">
            <SsqNumberPicker ref="pickerRef" @update:bet-numbers="betNumbers = $event" />
            <el-form label-width="80px" class="bet-form">
              <el-form-item label="注数">
                <el-input-number v-model="betCount" :min="1" :max="99" />
              </el-form-item>
              <el-form-item label="倍数">
                <el-input-number v-model="multiple" :min="1" :max="99" />
              </el-form-item>
              <el-form-item label="预计金额">
                <strong>{{ formatMoney(estimatedAmount) }}</strong>
                <span class="bet-hint">（单注 {{ PRICE_PER_BET }} 元）</span>
              </el-form-item>
            </el-form>
            <el-button type="primary" :loading="submitting" :disabled="!betNumbers" @click="handleBet">
              确认投注
            </el-button>
          </el-tab-pane>

          <el-tab-pane label="包号投注" name="package">
            <div class="package-tab">
              <p class="package-tab__desc">
                批量粘贴多注号码，系统自动解析、去重后逐注提交（复用单注接口 + 独立幂等键）。
              </p>
              <el-tooltip
                :disabled="!!issue?.issueNo"
                content="当前期号未加载，请先加载左侧期号信息"
                placement="top"
              >
                <el-button
                  type="primary"
                  plain
                  :disabled="!issue?.issueNo"
                  @click="packageDialogOpen = true"
                >
                  打开包号粘贴导入
                </el-button>
              </el-tooltip>
            </div>
          </el-tab-pane>

          <el-tab-pane label="追号投注" name="chase">
            <SsqNumberPicker ref="chasePickerRef" @update:bet-numbers="chaseNumbers = $event" />
            <el-form label-width="90px" class="bet-form">
              <el-form-item label="注数">
                <el-input-number v-model="chaseBetCount" :min="1" :max="99" />
              </el-form-item>
              <el-form-item label="倍数">
                <el-input-number v-model="chaseMultiple" :min="1" :max="99" />
              </el-form-item>
              <el-form-item label="追号期数">
                <el-input-number v-model="chasePeriods" :min="2" :max="50" />
              </el-form-item>
              <el-form-item label="中奖停追">
                <el-switch v-model="stopOnWin" />
              </el-form-item>
              <el-form-item label="每期金额">
                <strong>{{ formatMoney(chasePeriodAmount) }}</strong>
              </el-form-item>
            </el-form>
            <el-button type="primary" :loading="chaseSubmitting" :disabled="!chaseNumbers" @click="handleChase">
              发起追号
            </el-button>
          </el-tab-pane>
        </el-tabs>
      </section>
    </div>

    <PackageImportDialog
      v-model="packageDialogOpen"
      :issue-no="issue?.issueNo || ''"
      @success="onPackageSuccess"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as lotteryApi from '@/api/lottery'
import SsqNumberPicker from '@/components/lottery/SsqNumberPicker.vue'
import PackageImportDialog from '@/components/lottery/PackageImportDialog.vue'
import { PRICE_PER_BET, calcBetAmount } from '@/constants/lottery'
import { useWalletStore } from '@/stores/wallet'
import { formatDateTime, formatMoney } from '@/utils/format'

const walletStore = useWalletStore()

const issue = ref(null)
const issueLoading = ref(false)
const issueLoadError = ref('')
const betMode = ref('bet')
const betNumbers = ref('')
const chaseNumbers = ref('')
const betCount = ref(1)
const multiple = ref(1)
const chaseBetCount = ref(1)
const chaseMultiple = ref(1)
const chasePeriods = ref(5)
const stopOnWin = ref(true)
const submitting = ref(false)
const chaseSubmitting = ref(false)
const pickerRef = ref()
const chasePickerRef = ref()
const packageDialogOpen = ref(false)

const estimatedAmount = computed(() => calcBetAmount(betCount.value, multiple.value))
const chasePeriodAmount = computed(() => calcBetAmount(chaseBetCount.value, chaseMultiple.value))

async function loadIssue() {
  issueLoading.value = true
  issueLoadError.value = ''
  try {
    const response = await lotteryApi.getCurrentIssue('SSQ')
    issue.value = response.data.data
    if (!issue.value?.issueNo) {
      issue.value = null
      issueLoadError.value = '期号数据异常，请稍后重试'
    }
  } catch (err) {
    issue.value = null
    issueLoadError.value = err?.message || '加载当前期号失败，请稍后重试'
  } finally {
    issueLoading.value = false
  }
}

async function handleBet() {
  if (!issue.value?.issueNo || !betNumbers.value) {
    return
  }
  submitting.value = true
  try {
    await lotteryApi.placeBet({
      lotteryType: 'SSQ',
      issueNo: issue.value.issueNo,
      betNumbers: betNumbers.value,
      betCount: betCount.value,
      multiple: multiple.value,
      idempotentKey: `web_bet_${Date.now()}`,
    })
    ElMessage.success('投注成功')
    pickerRef.value?.reset()
    betNumbers.value = ''
    await walletStore.fetchBalance()
  } finally {
    submitting.value = false
  }
}

async function handleChase() {
  if (!issue.value?.issueNo || !chaseNumbers.value) {
    return
  }
  chaseSubmitting.value = true
  try {
    await lotteryApi.placeChase({
      lotteryType: 'SSQ',
      issueNo: issue.value.issueNo,
      betNumbers: chaseNumbers.value,
      betCount: chaseBetCount.value,
      multiple: chaseMultiple.value,
      chasePeriods: chasePeriods.value,
      stopOnWin: stopOnWin.value,
      idempotentKey: `web_chase_${Date.now()}`,
    })
    ElMessage.success('追号创建成功')
    chasePickerRef.value?.reset()
    chaseNumbers.value = ''
    await walletStore.fetchBalance()
  } finally {
    chaseSubmitting.value = false
  }
}

async function onPackageSuccess(result) {
  await walletStore.fetchBalance()
  ElMessage.info(`本批次提交 ${result.success} 注，可在注单中查看`)
}

onMounted(loadIssue)
</script>

<style scoped lang="scss">
.lottery-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-header {
  padding: 4px 0;
}

.page-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.lottery-layout {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 16px;
}

.issue-card,
.bet-card {
  padding: 18px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 2px);
}

.issue-card__badge {
  display: inline-block;
  margin-bottom: 10px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  color: #fbbf24;
  background: rgba(251, 191, 36, 0.12);
}

.issue-card__no {
  margin: 0 0 16px;
  font-size: 24px;
  color: var(--text-primary);
}

.issue-card__error {
  margin-bottom: 16px;
  padding: 10px 12px;
  border-radius: var(--border-radius);
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.25);

  p {
    margin: 0 0 10px;
    font-size: 13px;
    color: #f87171;
    line-height: 1.5;
  }
}

.issue-card__meta {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 16px;

  div {
    display: flex;
    flex-direction: column;
    gap: 4px;
    font-size: 12px;
    color: var(--text-secondary);

    strong {
      font-size: 14px;
      color: var(--text-primary);
    }
  }
}

.issue-card__draw {
  margin-bottom: 16px;
  padding: 10px 12px;
  border-radius: var(--border-radius);
  background: var(--bg-elevated);
  font-size: 13px;
  color: var(--text-primary);
}

.issue-card__link {
  font-size: 13px;
  color: var(--color-success);
  text-decoration: none;
}

.bet-form {
  margin: 16px 0;
}

.bet-hint {
  margin-left: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.package-tab {
  padding: 8px 0;

  &__desc {
    margin: 0 0 16px;
    font-size: 14px;
    color: var(--text-secondary);
    line-height: 1.6;
  }
}

@media (max-width: 960px) {
  .lottery-layout {
    grid-template-columns: 1fr;
  }
}
</style>
