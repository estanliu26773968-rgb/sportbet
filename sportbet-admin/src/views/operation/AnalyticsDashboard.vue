<template>
  <div class="cockpit-page">
    <div class="cockpit-header">
      <div>
        <h2 class="page-title">数据驾驶舱</h2>
        <p class="page-desc">Finance + Gaming + User 实时经营大屏</p>
      </div>
      <div class="header-right">
        <el-tag :type="wsConnected ? 'success' : 'info'" size="small">
          {{ wsConnected ? '实时连接' : '轮询模式' }}
        </el-tag>
        <span class="snapshot-time">{{ snapshotTime }}</span>
      </div>
    </div>

    <!-- KPI Cards -->
    <div class="kpi-grid">
      <div v-for="card in kpiCards" :key="card.key" class="kpi-card" :class="card.cls">
        <div class="kpi-label">{{ card.label }}</div>
        <div class="kpi-value">{{ card.value }}</div>
      </div>
    </div>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="16">
        <div class="panel-card">
          <h3>7日趋势</h3>
          <div ref="trendChartRef" class="chart-box" />
        </div>
      </el-col>
      <el-col :span="8">
        <div class="panel-card">
          <h3>产品线 GGR</h3>
          <div ref="ggrBarRef" class="chart-box" />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="8">
        <div class="panel-card">
          <h3>三方平台占比</h3>
          <div ref="pieChartRef" class="chart-box" />
        </div>
      </el-col>
      <el-col :span="8">
        <div class="panel-card">
          <h3>资金流</h3>
          <div class="flow-list">
            <div v-for="f in flowItems" :key="f.key" class="flow-item">
              <span>{{ f.label }}</span>
              <span :class="f.cls">{{ f.value }}</span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="panel-card risk-panel">
          <h3>风控面板</h3>
          <div class="risk-grid">
            <div v-for="r in riskItems" :key="r.key" class="risk-item">
              <span class="risk-val" :class="r.cls">{{ r.value }}</span>
              <span class="risk-label">{{ r.label }}</span>
            </div>
          </div>
          <div class="score-dist">
            <span>安全 {{ risk.scoreSafe ?? 0 }}</span>
            <span>低 {{ risk.scoreLow ?? 0 }}</span>
            <span>中 {{ risk.scoreMid ?? 0 }}</span>
            <span class="high">高 {{ risk.scoreHigh ?? 0 }}</span>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="8">
        <div class="panel-card">
          <h3>代理体系</h3>
          <div class="sub-stats">
            <div><span>代理人数</span><b>{{ agent.agentCount ?? 0 }}</b></div>
            <div><span>团队人数</span><b>{{ agent.teamCount ?? 0 }}</b></div>
            <div><span>今日新增</span><b class="gold">{{ agent.todayNewAgents ?? 0 }}</b></div>
            <div><span>佣金支出</span><b>{{ fmt(agent.totalCommissionOut) }}</b></div>
            <div><span>待结算</span><b class="warn">{{ fmt(agent.pendingCommission) }}</b></div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="panel-card">
          <h3>VIP 分布</h3>
          <div ref="vipChartRef" class="chart-box chart-box--sm" />
          <div class="sub-stats">
            <div><span>今日升级</span><b>{{ vip.todayUpgradeCount ?? 0 }}</b></div>
            <div><span>礼金发放</span><b>{{ fmt(vip.rewardIssuedAmount) }}</b></div>
            <div><span>待领取</span><b class="warn">{{ fmt(vip.pendingClaimAmount) }}</b></div>
          </div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="panel-card feed-panel">
          <h3>实时动态</h3>
          <div class="feed-list">
            <div v-for="(item, idx) in feed" :key="idx" class="feed-item" :class="{ alert: item.alert }">
              <span class="feed-type">{{ item.eventLabel }}</span>
              <span class="feed-detail">UID:{{ item.userId }} {{ fmt(item.amount) }}</span>
              <span class="feed-time">{{ formatTime(item.eventTime) }}</span>
            </div>
            <div v-if="!feed.length" class="feed-empty">暂无实时动态</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-alert v-if="lastAlert" :title="lastAlert" type="warning" show-icon closable style="margin-top:12px" @close="lastAlert=''" />
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, shallowRef } from 'vue'
import * as echarts from 'echarts'
import * as api from '@/api/analytics'

const data = ref(null)
const wsConnected = ref(false)
const lastAlert = ref('')
const snapshotTime = ref('')
let ws = null
let pollTimer = null
let charts = []

const trendChartRef = ref(null)
const ggrBarRef = ref(null)
const pieChartRef = ref(null)
const vipChartRef = ref(null)

const kpi = computed(() => data.value?.kpi ?? {})
const agent = computed(() => data.value?.agent ?? {})
const vip = computed(() => data.value?.vip ?? {})
const risk = computed(() => data.value?.risk ?? {})
const feed = computed(() => data.value?.realtimeFeed ?? [])
const trend = computed(() => data.value?.trend7d ?? {})

const kpiCards = computed(() => {
  const k = kpi.value
  return [
    { key: 'online', label: '在线用户', value: k.onlineUsers ?? 0, cls: '' },
    { key: 'new', label: '新增用户', value: k.newUsers ?? 0, cls: '' },
    { key: 'login', label: '登录用户', value: k.loginUsers ?? 0, cls: '' },
    { key: 'active', label: '活跃用户', value: k.activeUsers ?? 0, cls: '' },
    { key: 'first', label: '首充人数', value: k.firstRechargeUsers ?? 0, cls: 'gold' },
    { key: 'recharge', label: '充值金额', value: fmt(k.rechargeAmount), cls: 'green' },
    { key: 'withdraw', label: '提现金额', value: fmt(k.withdrawAmount), cls: 'red' },
    { key: 'bet', label: '下注金额', value: fmt(k.betAmount), cls: '' },
    { key: 'valid', label: '有效投注', value: fmt(k.validBetAmount), cls: '' },
    { key: 'wl', label: '输赢金额', value: fmt(k.winLossAmount), cls: '' },
    { key: 'ggr', label: 'GGR', value: fmt(k.ggrAmount), cls: 'gold' },
    { key: 'profit', label: '净利润', value: fmt(k.netProfit), cls: 'gold' },
  ]
})

const flowItems = computed(() => {
  const f = data.value?.financialFlow ?? {}
  return [
    { key: 'in', label: '充值流入', value: fmt(f.rechargeInflow), cls: 'green' },
    { key: 'out', label: '提现流出', value: fmt(f.withdrawOutflow), cls: 'red' },
    { key: 'tIn', label: '三方转入', value: fmt(f.thirdTransferIn), cls: '' },
    { key: 'tOut', label: '三方转出', value: fmt(f.thirdTransferOut), cls: '' },
    { key: 'comm', label: '佣金支出', value: fmt(f.commissionOut), cls: 'warn' },
    { key: 'vip', label: 'VIP礼金', value: fmt(f.vipRewardOut), cls: 'warn' },
    { key: 'act', label: '活动奖励', value: fmt(f.activityRewardOut), cls: 'warn' },
  ]
})

const riskItems = computed(() => {
  const r = risk.value
  return [
    { key: 'risk', label: '风险用户', value: r.riskUserCount ?? 0, cls: 'warn' },
    { key: 'frozen', label: '冻结用户', value: r.frozenUserCount ?? 0, cls: 'red' },
    { key: 'abn', label: '异常交易', value: r.abnormalTxCount ?? 0, cls: '' },
    { key: 'large', label: '大额交易', value: r.largeTxCount ?? 0, cls: 'warn' },
    { key: 'arb', label: '套利行为', value: r.arbitrageCount ?? 0, cls: 'red' },
  ]
})

function fmt(v) {
  if (v == null) return '0.00'
  return Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').slice(0, 19)
}

function applyData(cockpit) {
  data.value = cockpit
  snapshotTime.value = cockpit?.snapshotTime ? formatTime(cockpit.snapshotTime) : new Date().toLocaleString()
  renderCharts()
}

async function loadCockpit() {
  try {
    const res = await api.getAnalyticsCockpit({ trendDays: 7 })
    applyData(res.data.data)
  } catch (e) {
    console.error('cockpit load failed', e)
  }
}

function connectWs() {
  const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
  const host = location.host
  try {
    ws = new WebSocket(`${protocol}//${host}/ws/dashboard`)
    ws.onopen = () => { wsConnected.value = true }
    ws.onclose = () => {
      wsConnected.value = false
      setTimeout(connectWs, 5000)
    }
    ws.onmessage = (ev) => {
      try {
        const msg = JSON.parse(ev.data)
        if (msg.type === 'DASHBOARD_UPDATE') {
          applyData(msg.data)
        } else if (msg.type === 'ALERT') {
          lastAlert.value = `${msg.title}: ${msg.content}`
        }
      } catch (e) { /* ignore */ }
    }
    ws.onerror = () => { wsConnected.value = false }
  } catch (e) {
    wsConnected.value = false
  }
}

function renderCharts() {
  renderTrendChart()
  renderGgrBar()
  renderPieChart()
  renderVipChart()
}

function renderTrendChart() {
  if (!trendChartRef.value) return
  const chart = echarts.getInstanceByDom(trendChartRef.value) || echarts.init(trendChartRef.value)
  const t = trend.value
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    legend: { data: ['充值', '提现', 'GGR', '投注'], textStyle: { color: '#9a9aa8' } },
    grid: { left: 50, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: t.dates ?? [], axisLabel: { color: '#9a9aa8' } },
    yAxis: { type: 'value', axisLabel: { color: '#9a9aa8' }, splitLine: { lineStyle: { color: '#2a2d35' } } },
    series: [
      { name: '充值', type: 'line', smooth: true, data: (t.rechargeTrend ?? []).map(Number), itemStyle: { color: '#67c23a' } },
      { name: '提现', type: 'line', smooth: true, data: (t.withdrawTrend ?? []).map(Number), itemStyle: { color: '#f56c6c' } },
      { name: 'GGR', type: 'line', smooth: true, data: (t.ggrTrend ?? []).map(Number), itemStyle: { color: '#d4af37' } },
      { name: '投注', type: 'line', smooth: true, data: (t.betTrend ?? []).map(Number), itemStyle: { color: '#409eff' } },
    ],
  })
  charts.push(chart)
}

function renderGgrBar() {
  if (!ggrBarRef.value) return
  const chart = echarts.getInstanceByDom(ggrBarRef.value) || echarts.init(ggrBarRef.value)
  const products = trend.value.productGgrCompare ?? []
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 20, bottom: 40 },
    xAxis: { type: 'category', data: products.map(p => p.productLabel || p.productType), axisLabel: { color: '#9a9aa8', rotate: 30 } },
    yAxis: { type: 'value', axisLabel: { color: '#9a9aa8' }, splitLine: { lineStyle: { color: '#2a2d35' } } },
    series: [{ type: 'bar', data: products.map(p => Number(p.ggrAmount)), itemStyle: { color: '#d4af37' } }],
  })
  charts.push(chart)
}

function renderPieChart() {
  if (!pieChartRef.value) return
  const chart = echarts.getInstanceByDom(pieChartRef.value) || echarts.init(pieChartRef.value)
  const products = (data.value?.products ?? []).filter(p => !['SPORT', 'LOTTERY'].includes(p.productType))
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie', radius: ['40%', '70%'],
      data: products.map(p => ({ name: p.productLabel || p.productType, value: Number(p.betAmount) })),
      label: { color: '#e8e8ec' },
    }],
  })
  charts.push(chart)
}

function renderVipChart() {
  if (!vipChartRef.value) return
  const chart = echarts.getInstanceByDom(vipChartRef.value) || echarts.init(vipChartRef.value)
  const levels = vip.value.levels ?? []
  chart.setOption({
    backgroundColor: 'transparent',
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 10, top: 10, bottom: 30 },
    xAxis: { type: 'category', data: levels.map(l => l.levelCode), axisLabel: { color: '#9a9aa8', fontSize: 10 } },
    yAxis: { type: 'value', axisLabel: { color: '#9a9aa8' }, splitLine: { lineStyle: { color: '#2a2d35' } } },
    series: [{ type: 'bar', data: levels.map(l => l.count), itemStyle: { color: '#409eff' } }],
  })
  charts.push(chart)
}

function handleResize() {
  charts.forEach(c => c?.resize())
}

onMounted(() => {
  loadCockpit()
  connectWs()
  pollTimer = setInterval(loadCockpit, 10000)
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  if (ws) ws.close()
  if (pollTimer) clearInterval(pollTimer)
  charts.forEach(c => c?.dispose())
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.cockpit-page { padding: 0 0 24px; }
.cockpit-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 16px; }
.header-right { display: flex; align-items: center; gap: 12px; }
.snapshot-time { color: #9a9aa8; font-size: 13px; }
.kpi-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; margin-bottom: 16px; }
.kpi-card { background: #1a1d24; border-radius: 8px; padding: 14px 16px; border: 1px solid #2a2d35; }
.kpi-label { color: #9a9aa8; font-size: 12px; }
.kpi-value { font-size: 20px; font-weight: 700; margin-top: 6px; color: #e8e8ec; }
.kpi-card.gold .kpi-value { color: #d4af37; }
.kpi-card.green .kpi-value { color: #67c23a; }
.kpi-card.red .kpi-value { color: #f56c6c; }
.chart-row { margin-bottom: 16px; }
.panel-card { background: #1a1d24; border-radius: 8px; padding: 16px; border: 1px solid #2a2d35; height: 100%; }
.panel-card h3 { margin: 0 0 12px; font-size: 15px; color: #f0d878; }
.chart-box { height: 280px; }
.chart-box--sm { height: 160px; }
.flow-list { display: flex; flex-direction: column; gap: 10px; }
.flow-item { display: flex; justify-content: space-between; font-size: 14px; color: #e8e8ec; }
.flow-item .green { color: #67c23a; }
.flow-item .red { color: #f56c6c; }
.flow-item .warn { color: #e6a23c; }
.risk-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.risk-item { text-align: center; }
.risk-val { display: block; font-size: 22px; font-weight: 700; }
.risk-val.warn { color: #e6a23c; }
.risk-val.red { color: #f56c6c; }
.risk-label { font-size: 12px; color: #9a9aa8; }
.score-dist { display: flex; justify-content: space-between; margin-top: 16px; font-size: 12px; color: #9a9aa8; }
.score-dist .high { color: #f56c6c; }
.sub-stats { display: flex; flex-direction: column; gap: 8px; font-size: 14px; }
.sub-stats div { display: flex; justify-content: space-between; }
.sub-stats b { color: #e8e8ec; }
.sub-stats .gold { color: #d4af37; }
.sub-stats .warn { color: #e6a23c; }
.feed-list { max-height: 240px; overflow-y: auto; }
.feed-item { display: flex; gap: 8px; padding: 8px 0; border-bottom: 1px solid #2a2d35; font-size: 13px; flex-wrap: wrap; }
.feed-item.alert { background: rgba(245,108,108,0.1); border-radius: 4px; padding: 8px; }
.feed-type { color: #d4af37; min-width: 40px; }
.feed-detail { flex: 1; color: #e8e8ec; }
.feed-time { color: #9a9aa8; font-size: 11px; }
.feed-empty { color: #9a9aa8; text-align: center; padding: 20px; }
@media (max-width: 1400px) { .kpi-grid { grid-template-columns: repeat(4, 1fr); } }
</style>
