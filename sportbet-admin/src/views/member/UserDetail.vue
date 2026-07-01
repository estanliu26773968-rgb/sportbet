<template>
  <div v-loading="pageLoading">
    <div class="page-header">
      <div class="header-left">
        <el-button link type="primary" @click="router.back()">
          <el-icon><ArrowLeft /></el-icon>
          返回
        </el-button>
        <h2 class="page-title">会员详情</h2>
        <el-tag v-if="userDetail" :type="getUserStatusTagType(userDetail.status)" size="small">
          {{ userDetail.statusDesc || getUserStatusLabel(userDetail.status) }}
        </el-tag>
      </div>
      <div v-if="userStore.canWrite && userDetail" class="header-actions">
        <el-button
          v-if="userDetail.status === 1"
          type="warning"
          @click="handleFreeze"
        >
          冻结账号
        </el-button>
        <el-button
          v-else-if="userDetail.status === 2"
          type="success"
          @click="handleUnfreeze"
        >
          解冻账号
        </el-button>
      </div>
    </div>

    <div v-if="userDetail" class="overview-grid">
      <div class="page-card overview-card">
        <h3 class="card-title">账户概览</h3>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="用户ID">{{ userDetail.userId }}</el-descriptions-item>
          <el-descriptions-item label="用户名">{{ userDetail.username }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ userDetail.phone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="邀请码">{{ userDetail.inviteCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="代理ID">{{ userDetail.agentId ?? '—' }}</el-descriptions-item>
          <el-descriptions-item label="KYC">
            <el-tag :type="getKycTagType(userDetail.kycStatus)" size="small">
              {{ getKycLabel(userDetail.kycStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="法币余额">
            {{ formatMoney(walletDetail?.fiatBalance) }}
          </el-descriptions-item>
          <el-descriptions-item label="法币冻结">
            {{ formatMoney(walletDetail?.fiatFrozen) }}
          </el-descriptions-item>
          <el-descriptions-item label="USDT余额">
            {{ formatMoney(walletDetail?.usdtBalance, 'USDT') }}
          </el-descriptions-item>
          <el-descriptions-item label="USDT冻结">
            {{ formatMoney(walletDetail?.usdtFrozen, 'USDT') }}
          </el-descriptions-item>
          <el-descriptions-item label="累计充值">
            <span class="dev-field">接口开发中</span>
          </el-descriptions-item>
          <el-descriptions-item label="累计提现">
            <span class="dev-field">接口开发中</span>
          </el-descriptions-item>
          <el-descriptions-item label="累计投注">
            <span class="dev-field">接口开发中</span>
          </el-descriptions-item>
          <el-descriptions-item label="累计盈利">
            <span class="dev-field">接口开发中</span>
          </el-descriptions-item>
          <el-descriptions-item label="最后登录">
            {{ formatDateTime(userDetail.lastLoginAt) }}
          </el-descriptions-item>
          <el-descriptions-item label="登录IP">
            <span class="dev-field">接口开发中</span>
          </el-descriptions-item>
          <el-descriptions-item label="设备信息">
            <span class="dev-field">接口开发中</span>
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">
            {{ formatDateTime(userDetail.registerTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="代理层级">
            {{ agentInfo?.agentLevel || '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="下级人数">
            {{ agentInfo?.teamCount ?? '—' }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </div>

    <div v-if="userDetail" class="page-card tabs-card">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="基础信息" name="basic">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="用户ID">{{ userDetail.userId }}</el-descriptions-item>
            <el-descriptions-item label="用户名">{{ userDetail.username }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ userDetail.phone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">
              <span class="dev-field">接口开发中</span>
            </el-descriptions-item>
            <el-descriptions-item label="邀请码">{{ userDetail.inviteCode || '—' }}</el-descriptions-item>
            <el-descriptions-item label="代理ID">{{ userDetail.agentId ?? '—' }}</el-descriptions-item>
            <el-descriptions-item label="账号状态">
              <el-tag :type="getUserStatusTagType(userDetail.status)" size="small">
                {{ userDetail.statusDesc || getUserStatusLabel(userDetail.status) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="KYC状态">
              <el-tag :type="getKycTagType(userDetail.kycStatus)" size="small">
                {{ getKycLabel(userDetail.kycStatus) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="注册时间">
              {{ formatDateTime(userDetail.registerTime) }}
            </el-descriptions-item>
            <el-descriptions-item label="最后登录">
              {{ formatDateTime(userDetail.lastLoginAt) }}
            </el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>

        <el-tab-pane label="资金信息" name="wallet">
          <el-table v-if="walletDetail?.accounts?.length" :data="walletDetail.accounts" stripe border>
            <el-table-column prop="accountType" label="账户类型" min-width="120" />
            <el-table-column prop="currency" label="币种" width="90" />
            <el-table-column prop="chainType" label="链类型" width="100">
              <template #default="{ row }">{{ row.chainType || '—' }}</template>
            </el-table-column>
            <el-table-column prop="availableBalance" label="可用余额" min-width="130">
              <template #default="{ row }">
                {{ formatMoney(row.availableBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
              </template>
            </el-table-column>
            <el-table-column prop="frozenBalance" label="冻结余额" min-width="130">
              <template #default="{ row }">
                {{ formatMoney(row.frozenBalance, row.currency === 'USDT' ? 'USDT' : 'CNY') }}
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="80" />
          </el-table>
          <el-empty v-else description="暂无钱包账户数据" />
        </el-tab-pane>

        <el-tab-pane label="登录记录" name="login">
          <el-empty description="登录记录接口开发中，暂无法展示数据">
            <template #image>
              <el-icon :size="48" color="var(--text-secondary)"><Tools /></el-icon>
            </template>
          </el-empty>
        </el-tab-pane>

        <el-tab-pane label="投注记录" name="bet">
          <OrderTable
            :loading="tabLoading.bet"
            :records="betRecords"
            :total="betTotal"
            :page-num="betQuery.pageNum"
            :page-size="betQuery.pageSize"
            @page-change="fetchBetRecords"
          />
        </el-tab-pane>

        <el-tab-pane label="充值记录" name="recharge">
          <RechargeTable
            :loading="tabLoading.recharge"
            :fiat-records="fiatRechargeRecords"
            :crypto-records="cryptoRechargeRecords"
            :fiat-total="fiatRechargeTotal"
            :crypto-total="cryptoRechargeTotal"
            :page-num="rechargeQuery.pageNum"
            :page-size="rechargeQuery.pageSize"
            @page-change="fetchRechargeRecords"
          />
        </el-tab-pane>

        <el-tab-pane label="提款记录" name="withdraw">
          <OrderTable
            :loading="tabLoading.withdraw"
            :records="withdrawRecords"
            :total="withdrawTotal"
            :page-num="withdrawQuery.pageNum"
            :page-size="withdrawQuery.pageSize"
            @page-change="fetchWithdrawRecords"
          />
        </el-tab-pane>

        <el-tab-pane label="代理关系" name="agent">
          <template v-if="agentInfo">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="代理ID">{{ agentInfo.agentId }}</el-descriptions-item>
              <el-descriptions-item label="代理编码">{{ agentInfo.agentCode || '—' }}</el-descriptions-item>
              <el-descriptions-item label="代理层级">{{ agentInfo.agentLevel || '—' }}</el-descriptions-item>
              <el-descriptions-item label="上级代理ID">{{ agentInfo.parentAgentId ?? '—' }}</el-descriptions-item>
              <el-descriptions-item label="代理路径">{{ agentInfo.agentPath || '—' }}</el-descriptions-item>
              <el-descriptions-item label="团队人数">{{ agentInfo.teamCount ?? '—' }}</el-descriptions-item>
              <el-descriptions-item label="团队投注额">
                {{ formatMoney(agentInfo.totalBetAmount) }}
              </el-descriptions-item>
              <el-descriptions-item label="累计佣金">
                {{ formatMoney(agentInfo.totalCommission) }}
              </el-descriptions-item>
            </el-descriptions>
          </template>
          <el-empty v-else description="该用户暂无代理信息" />
        </el-tab-pane>

        <el-tab-pane label="KYC信息" name="kyc">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="KYC状态">
              <el-tag :type="getKycTagType(userDetail.kycStatus)" size="small">
                {{ getKycLabel(userDetail.kycStatus) }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="实名信息">
              <span class="dev-field">接口开发中</span>
            </el-descriptions-item>
            <el-descriptions-item label="证件号码">
              <span class="dev-field">接口开发中</span>
            </el-descriptions-item>
            <el-descriptions-item label="审核记录">
              <span class="dev-field">接口开发中</span>
            </el-descriptions-item>
          </el-descriptions>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as userApi from '@/api/user'
import * as walletApi from '@/api/wallet'
import * as memberRelatedApi from '@/api/memberRelated'
import OrderTable from '@/components/member/OrderTable.vue'
import RechargeTable from '@/components/member/RechargeTable.vue'
import { useUserStore } from '@/stores/user'
import { formatDateTime, formatMoney } from '@/utils/format'
import {
  getKycLabel,
  getKycTagType,
  getUserStatusLabel,
  getUserStatusTagType,
} from '@/constants/userStatus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const userId = computed(() => Number(route.params.userId))

const pageLoading = ref(false)
const userDetail = ref(null)
const walletDetail = ref(null)
const agentInfo = ref(null)
const activeTab = ref('basic')

const tabLoading = reactive({
  bet: false,
  recharge: false,
  withdraw: false,
})

const betRecords = ref([])
const betTotal = ref(0)
const betQuery = reactive({ pageNum: 1, pageSize: 10 })

const fiatRechargeRecords = ref([])
const fiatRechargeTotal = ref(0)
const cryptoRechargeRecords = ref([])
const cryptoRechargeTotal = ref(0)
const rechargeQuery = reactive({ pageNum: 1, pageSize: 10 })

const withdrawRecords = ref([])
const withdrawTotal = ref(0)
const withdrawQuery = reactive({ pageNum: 1, pageSize: 10 })

const loadedTabs = reactive({
  bet: false,
  recharge: false,
  withdraw: false,
})

async function loadCoreData() {
  pageLoading.value = true
  try {
    const [userRes, walletRes, agentRes] = await Promise.all([
      userApi.getUserDetail(userId.value),
      walletApi.getWalletDetail(userId.value),
      memberRelatedApi.listAgents({ userId: userId.value, pageNum: 1, pageSize: 1 }),
    ])
    userDetail.value = userRes.data.data
    walletDetail.value = walletRes.data.data
    agentInfo.value = agentRes.data.data?.records?.[0] ?? null
  } finally {
    pageLoading.value = false
  }
}

async function fetchBetRecords(pageNum = betQuery.pageNum) {
  betQuery.pageNum = pageNum
  tabLoading.bet = true
  try {
    const res = await memberRelatedApi.listSportsbookOrders({
      userId: userId.value,
      pageNum: betQuery.pageNum,
      pageSize: betQuery.pageSize,
    })
    const data = res.data.data
    betRecords.value = data?.records ?? []
    betTotal.value = data?.total ?? 0
    loadedTabs.bet = true
  } finally {
    tabLoading.bet = false
  }
}

async function fetchRechargeRecords(pageNum = rechargeQuery.pageNum) {
  rechargeQuery.pageNum = pageNum
  tabLoading.recharge = true
  try {
    const params = {
      userId: userId.value,
      pageNum: rechargeQuery.pageNum,
      pageSize: rechargeQuery.pageSize,
    }
    const [fiatRes, cryptoRes] = await Promise.all([
      memberRelatedApi.listRechargeOrders(params),
      memberRelatedApi.listCryptoRecharge(params),
    ])
    fiatRechargeRecords.value = fiatRes.data.data?.records ?? []
    fiatRechargeTotal.value = fiatRes.data.data?.total ?? 0
    cryptoRechargeRecords.value = cryptoRes.data.data?.records ?? []
    cryptoRechargeTotal.value = cryptoRes.data.data?.total ?? 0
    loadedTabs.recharge = true
  } finally {
    tabLoading.recharge = false
  }
}

async function fetchWithdrawRecords(pageNum = withdrawQuery.pageNum) {
  withdrawQuery.pageNum = pageNum
  tabLoading.withdraw = true
  try {
    const res = await memberRelatedApi.listCryptoWithdraw({
      userId: userId.value,
      pageNum: withdrawQuery.pageNum,
      pageSize: withdrawQuery.pageSize,
    })
    const data = res.data.data
    withdrawRecords.value = data?.records ?? []
    withdrawTotal.value = data?.total ?? 0
    loadedTabs.withdraw = true
  } finally {
    tabLoading.withdraw = false
  }
}

function handleTabChange(name) {
  if (name === 'bet' && !loadedTabs.bet) {
    fetchBetRecords()
  }
  if (name === 'recharge' && !loadedTabs.recharge) {
    fetchRechargeRecords()
  }
  if (name === 'withdraw' && !loadedTabs.withdraw) {
    fetchWithdrawRecords()
  }
}

async function handleFreeze() {
  await ElMessageBox.confirm(`确定冻结用户 ${userDetail.value.username}？`, '冻结用户', { type: 'warning' })
  await userApi.freezeUser({ userId: userId.value })
  ElMessage.success('用户已冻结')
  await loadCoreData()
}

async function handleUnfreeze() {
  await ElMessageBox.confirm(`确定解冻用户 ${userDetail.value.username}？`, '解冻用户', { type: 'warning' })
  await userApi.unfreezeUser({ userId: userId.value })
  ElMessage.success('用户已解冻')
  await loadCoreData()
}

onMounted(loadCoreData)
</script>

<style scoped lang="scss">
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-actions {
  display: flex;
  gap: 8px;
}

.overview-grid {
  margin-bottom: var(--layout-gap);
}

.card-title {
  margin: 0 0 16px;
  font-size: 15px;
}

.tabs-card {
  margin-top: 0;
}

.dev-field {
  color: var(--text-secondary);
  font-size: 13px;
}
</style>
