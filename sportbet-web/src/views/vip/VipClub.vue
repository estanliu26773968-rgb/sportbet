<template>
  <div class="casino-page vip-page">
    <header class="page-header">
      <h1 class="page-title">VIP 俱乐部</h1>
      <p class="page-desc">成长值升级 · 专属返水 · 晋级礼金</p>
    </header>

    <section v-loading="infoLoading" class="vip-hero">
      <div class="vip-hero__badge">
        <span class="vip-hero__level">{{ info?.levelName || '普通会员' }}</span>
        <span class="vip-hero__code">{{ info?.levelCode || 'VIP0' }}</span>
      </div>
      <div class="vip-hero__progress">
        <div class="progress-head">
          <span>成长进度</span>
          <span v-if="info?.nextLevelName">
            距离 {{ info.nextLevelName }} 还需 {{ info.growthToNext ?? 0 }} 成长值
          </span>
          <span v-else>已达最高等级</span>
        </div>
        <el-progress
          :percentage="info?.progressPercent ?? 0"
          :stroke-width="12"
          color="#00e701"
        />
        <div class="progress-foot">
          <span>当前 {{ info?.currentGrowth ?? 0 }}</span>
          <span v-if="info?.nextLevelRequiredGrowth">目标 {{ info.nextLevelRequiredGrowth }}</span>
        </div>
      </div>
      <div v-if="claimableRewards.length" class="vip-hero__rewards">
        <el-button
          v-for="item in claimableRewards"
          :key="item.recordId"
          type="primary"
          size="small"
          :loading="claimingId === item.recordId"
          :disabled="!item.canClaim"
          @click="handleClaim(item.recordId)"
        >
          领取{{ item.rewardTypeLabel }} {{ formatMoney(item.rewardAmount) }}
        </el-button>
      </div>
    </section>

    <section class="vip-stats">
      <div class="vip-stat-card">
        <span class="vip-stat-card__label">累计投注</span>
        <strong class="vip-stat-card__value">{{ formatMoney(info?.totalBet) }}</strong>
      </div>
      <div class="vip-stat-card">
        <span class="vip-stat-card__label">今日投注</span>
        <strong class="vip-stat-card__value">{{ formatMoney(info?.todayBet) }}</strong>
      </div>
      <div class="vip-stat-card">
        <span class="vip-stat-card__label">有效流水</span>
        <strong class="vip-stat-card__value">{{ formatMoney(info?.validTurnover) }}</strong>
      </div>
      <div class="vip-stat-card">
        <span class="vip-stat-card__label">累计返水</span>
        <strong class="vip-stat-card__value">{{ formatMoney(info?.totalRebate) }}</strong>
      </div>
    </section>

    <section class="page-section">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="等级说明" name="levels">
          <el-table v-loading="levelsLoading" :data="levels" stripe empty-text="暂无等级配置">
            <el-table-column prop="levelCode" label="等级" width="90" />
            <el-table-column prop="levelName" label="名称" min-width="120" />
            <el-table-column prop="requiredGrowth" label="升级成长值" width="120" />
            <el-table-column prop="retentionTurnover" label="保级流水(30天)" width="130" />
            <el-table-column prop="rebateRatePercent" label="返水比例" width="100" />
            <el-table-column prop="upgradeBonus" label="晋级礼金" width="100">
              <template #default="{ row }">{{ formatMoney(row.upgradeBonus) }}</template>
            </el-table-column>
            <el-table-column prop="weeklyBonus" label="周礼金" width="90">
              <template #default="{ row }">{{ formatMoney(row.weeklyBonus) }}</template>
            </el-table-column>
            <el-table-column prop="monthlyBonus" label="月礼金" width="90">
              <template #default="{ row }">{{ formatMoney(row.monthlyBonus) }}</template>
            </el-table-column>
            <el-table-column prop="birthdayBonus" label="生日礼金" width="100">
              <template #default="{ row }">{{ formatMoney(row.birthdayBonus) }}</template>
            </el-table-column>
            <el-table-column label="专属客服" width="90">
              <template #default="{ row }">{{ row.dedicatedCs ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column prop="privilegeDesc" label="权益说明" min-width="160" show-overflow-tooltip />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="成长记录" name="growth">
          <el-table v-loading="growthLoading" :data="growthRecords" stripe empty-text="暂无成长记录">
            <el-table-column prop="statDate" label="日期" width="120" />
            <el-table-column prop="sourceTypeLabel" label="来源" min-width="120" />
            <el-table-column prop="sourceAmount" label="有效金额" width="120">
              <template #default="{ row }">{{ formatMoney(row.sourceAmount) }}</template>
            </el-table-column>
            <el-table-column prop="growthValue" label="成长值" width="100" />
            <el-table-column prop="beforeLevel" label="变更前" width="90" />
            <el-table-column prop="afterLevel" label="变更后" width="90" />
            <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
          </el-table>
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="growthQuery.pageNum"
              v-model:page-size="growthQuery.pageSize"
              :total="growthTotal"
              layout="total, prev, pager, next"
              background
              @current-change="loadGrowthRecords"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="奖励记录" name="reward">
          <el-table v-loading="rewardLoading" :data="rewardRecords" stripe empty-text="暂无奖励记录">
            <el-table-column prop="rewardTypeLabel" label="类型" width="110" />
            <el-table-column prop="levelCode" label="等级" width="90" />
            <el-table-column prop="rewardAmount" label="金额" width="120">
              <template #default="{ row }">{{ formatMoney(row.rewardAmount) }}</template>
            </el-table-column>
            <el-table-column prop="statusLabel" label="状态" width="100" />
            <el-table-column prop="rewardPeriod" label="周期" min-width="120" />
            <el-table-column prop="claimTime" label="领取时间" min-width="170">
              <template #default="{ row }">{{ formatDateTime(row.claimTime) }}</template>
            </el-table-column>
            <el-table-column prop="issueTime" label="发放时间" min-width="170">
              <template #default="{ row }">{{ formatDateTime(row.issueTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 'PENDING_CLAIM'"
                  link
                  type="primary"
                  :loading="claimingId === row.id"
                  @click="handleClaim(row.id)"
                >
                  领取
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="rewardQuery.pageNum"
              v-model:page-size="rewardQuery.pageSize"
              :total="rewardTotal"
              layout="total, prev, pager, next"
              background
              @current-change="loadRewardRecords"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="返水记录" name="rebate">
          <el-table v-loading="rebateLoading" :data="rebateRecords" stripe empty-text="暂无返水记录">
            <el-table-column prop="rewardPeriod" label="周期" min-width="120" />
            <el-table-column prop="levelCode" label="等级" width="90" />
            <el-table-column prop="rewardAmount" label="返水金额" width="120">
              <template #default="{ row }">{{ formatMoney(row.rewardAmount) }}</template>
            </el-table-column>
            <el-table-column prop="statusLabel" label="状态" width="100" />
            <el-table-column prop="issueTime" label="发放时间" min-width="170">
              <template #default="{ row }">{{ formatDateTime(row.issueTime) }}</template>
            </el-table-column>
          </el-table>
          <div class="pagination-wrap">
            <el-pagination
              v-model:current-page="rebateQuery.pageNum"
              v-model:page-size="rebateQuery.pageSize"
              :total="rebateTotal"
              layout="total, prev, pager, next"
              background
              @current-change="loadRebateRecords"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as vipApi from '@/api/vip'
import { formatDateTime, formatMoney } from '@/utils/format'

const info = ref(null)
const infoLoading = ref(false)
const levels = ref([])
const levelsLoading = ref(false)
const activeTab = ref('levels')

const growthRecords = ref([])
const growthTotal = ref(0)
const growthLoading = ref(false)
const growthQuery = reactive({ pageNum: 1, pageSize: 10 })

const rewardRecords = ref([])
const rewardTotal = ref(0)
const rewardLoading = ref(false)
const rewardQuery = reactive({ pageNum: 1, pageSize: 10 })

const rebateRecords = ref([])
const rebateTotal = ref(0)
const rebateLoading = ref(false)
const rebateQuery = reactive({ pageNum: 1, pageSize: 10 })

const claimingId = ref(null)

const claimableRewards = computed(() => info.value?.claimableRewards ?? [])

async function loadInfo() {
  infoLoading.value = true
  try {
    const res = await vipApi.getVipInfo()
    info.value = res.data.data
  } catch {
    info.value = null
  } finally {
    infoLoading.value = false
  }
}

async function loadLevels() {
  levelsLoading.value = true
  try {
    const res = await vipApi.getVipLevels()
    levels.value = res.data.data ?? []
  } catch {
    levels.value = []
  } finally {
    levelsLoading.value = false
  }
}

async function loadGrowthRecords() {
  growthLoading.value = true
  try {
    const res = await vipApi.getGrowthRecords({ ...growthQuery })
    growthRecords.value = res.data.data?.records ?? []
    growthTotal.value = res.data.data?.total ?? 0
  } catch {
    growthRecords.value = []
    growthTotal.value = 0
  } finally {
    growthLoading.value = false
  }
}

async function loadRewardRecords() {
  rewardLoading.value = true
  try {
    const res = await vipApi.getRewardRecords({ ...rewardQuery })
    rewardRecords.value = res.data.data?.records ?? []
    rewardTotal.value = res.data.data?.total ?? 0
  } catch {
    rewardRecords.value = []
    rewardTotal.value = 0
  } finally {
    rewardLoading.value = false
  }
}

async function loadRebateRecords() {
  rebateLoading.value = true
  try {
    const res = await vipApi.getRebateRecords({ ...rebateQuery })
    rebateRecords.value = res.data.data?.records ?? []
    rebateTotal.value = res.data.data?.total ?? 0
  } catch {
    rebateRecords.value = []
    rebateTotal.value = 0
  } finally {
    rebateLoading.value = false
  }
}

async function handleClaim(recordId) {
  claimingId.value = recordId
  try {
    await vipApi.receiveReward(recordId)
    ElMessage.success('领取成功')
    await loadInfo()
    if (activeTab.value === 'reward') {
      await loadRewardRecords()
    }
  } finally {
    claimingId.value = null
  }
}

function handleTabChange(name) {
  if (name === 'growth' && !growthRecords.value.length) {
    loadGrowthRecords()
  } else if (name === 'reward' && !rewardRecords.value.length) {
    loadRewardRecords()
  } else if (name === 'rebate' && !rebateRecords.value.length) {
    loadRebateRecords()
  }
}

onMounted(async () => {
  await Promise.all([loadInfo(), loadLevels()])
})
</script>

<style scoped lang="scss">
@import '@/styles/casino-page.scss';

.vip-hero {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 20px;
  margin-bottom: 16px;
  border-radius: calc(var(--border-radius) + 2px);
  background: linear-gradient(135deg, rgba(0, 231, 1, 0.1), rgba(33, 55, 67, 0.95));
  border: 1px solid rgba(0, 231, 1, 0.2);
}

.vip-hero__badge {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.vip-hero__level {
  font-size: 28px;
  font-weight: 700;
  color: var(--color-success);
}

.vip-hero__code {
  font-size: 14px;
  color: var(--text-secondary);
}

.vip-hero__progress {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.progress-head,
.progress-foot {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-secondary);
}

.vip-hero__rewards {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.vip-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.vip-stat-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 18px;
  border-radius: calc(var(--border-radius) + 2px);
  background: var(--bg-elevated);
  border: 1px solid rgba(255, 255, 255, 0.06);
}

.vip-stat-card__label {
  font-size: 13px;
  color: var(--text-secondary);
}

.vip-stat-card__value {
  font-size: 22px;
  color: var(--text-primary);
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

@media (max-width: 900px) {
  .vip-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
