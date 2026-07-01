<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">百家乐管理</h2>
    </div>
    <div class="page-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="牌桌管理" name="tables">
          <div class="toolbar">
            <el-button type="primary" @click="openTableDialog()">新增桌台</el-button>
            <el-button @click="loadTables">刷新</el-button>
          </div>
          <el-table v-loading="tableLoading" :data="tables" stripe>
            <el-table-column prop="tableCode" label="编码" width="140" />
            <el-table-column prop="tableName" label="名称" min-width="160" />
            <el-table-column prop="tableType" label="类型" width="100" />
            <el-table-column label="限红" width="160">
              <template #default="{ row }">{{ row.minBet }} - {{ row.maxBet }}</template>
            </el-table-column>
            <el-table-column prop="onlinePlayers" label="在线" width="80" />
            <el-table-column prop="status" label="状态" width="80">
              <template #default="{ row }">{{ row.status === 1 ? '开放' : '维护' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openTableDialog(row)">编辑</el-button>
                <el-button link type="danger" @click="handleClose(row)">关闭</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="局记录" name="rounds">
          <div class="toolbar">
            <el-select v-model="roundTableId" placeholder="选择桌台" style="width: 220px" @change="loadRounds">
              <el-option v-for="t in tables" :key="t.tableId" :label="t.tableName" :value="t.tableId" />
            </el-select>
            <el-button @click="loadRounds">刷新</el-button>
          </div>
          <el-table v-loading="roundLoading" :data="rounds" stripe>
            <el-table-column prop="roundNo" label="局号" width="140" />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column prop="result" label="结果" width="80" />
            <el-table-column label="点数" width="120">
              <template #default="{ row }">庄{{ row.bankerPoint }} / 闲{{ row.playerPoint }}</template>
            </el-table-column>
            <el-table-column prop="totalBetAmount" label="投注额" width="120" />
            <el-table-column prop="totalPayoutAmount" label="派奖额" width="120" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="注单" name="orders">
          <div class="toolbar">
            <el-input v-model="orderQuery.orderNo" placeholder="订单号" clearable style="width: 180px" />
            <el-input v-model="orderQuery.userId" placeholder="用户ID" clearable style="width: 140px" />
            <el-button type="primary" @click="loadOrders">查询</el-button>
          </div>
          <el-table v-loading="orderLoading" :data="orders" stripe>
            <el-table-column prop="orderNo" label="订单号" width="160" />
            <el-table-column prop="userId" label="用户" width="100" />
            <el-table-column prop="roundNo" label="局号" width="140" />
            <el-table-column prop="totalStake" label="投注" width="100" />
            <el-table-column prop="winAmount" label="派奖" width="100" />
            <el-table-column prop="status" label="状态" width="90" />
            <el-table-column prop="settleResult" label="输赢" width="80" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="报表" name="stats">
          <div class="toolbar">
            <el-date-picker
              v-model="statRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              start-placeholder="开始"
              end-placeholder="结束"
            />
            <el-button type="primary" @click="loadStats">查询</el-button>
          </div>
          <el-table v-loading="statLoading" :data="stats" stripe>
            <el-table-column prop="statDate" label="日期" width="120" />
            <el-table-column prop="tableId" label="桌台" width="100" />
            <el-table-column prop="betAmount" label="投注额" width="120" />
            <el-table-column prop="payoutAmount" label="派奖额" width="120" />
            <el-table-column prop="ggr" label="GGR" width="120" />
            <el-table-column prop="bettorCount" label="玩家数" width="90" />
            <el-table-column prop="onlinePeak" label="在线峰值" width="100" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="风控" name="risk">
          <el-form :model="riskForm" label-width="100px" style="max-width: 480px">
            <el-form-item label="用户ID">
              <el-input v-model="riskForm.userId" />
            </el-form-item>
            <el-form-item label="投注金额">
              <el-input-number v-model="riskForm.amount" :min="1" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="riskLoading" @click="runRisk">试算</el-button>
            </el-form-item>
          </el-form>
          <el-alert v-if="riskResult" :title="riskResult.decision" :type="riskResult.passed ? 'success' : 'warning'" show-icon />
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="tableDialogVisible" :title="tableForm.id ? '编辑桌台' : '新增桌台'" width="520px">
      <el-form :model="tableForm" label-width="100px">
        <el-form-item label="编码"><el-input v-model="tableForm.tableCode" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="tableForm.tableName" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="tableForm.tableType">
            <el-option label="经典" value="CLASSIC" />
            <el-option label="极速" value="SPEED" />
            <el-option label="旗舰厅" value="FLAGSHIP" />
          </el-select>
        </el-form-item>
        <el-form-item label="最低注"><el-input-number v-model="tableForm.minBet" :min="1" /></el-form-item>
        <el-form-item label="最高注"><el-input-number v-model="tableForm.maxBet" :min="1" /></el-form-item>
        <el-form-item label="荷官"><el-input v-model="tableForm.dealerName" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="tableForm.status">
            <el-option label="维护" :value="0" />
            <el-option label="开放" :value="1" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="tableDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="tableSaving" @click="saveTable">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as baccaratApi from '@/api/baccarat'

const activeTab = ref('tables')
const tables = ref([])
const rounds = ref([])
const orders = ref([])
const stats = ref([])
const tableLoading = ref(false)
const roundLoading = ref(false)
const orderLoading = ref(false)
const statLoading = ref(false)
const riskLoading = ref(false)
const tableSaving = ref(false)
const roundTableId = ref(null)
const tableDialogVisible = ref(false)
const riskResult = ref(null)
const statRange = ref([])

const orderQuery = reactive({ orderNo: '', userId: '', pageNum: 1, pageSize: 20 })
const riskForm = reactive({ userId: '', amount: 100 })
const tableForm = reactive({
  id: null, tableCode: '', tableName: '', tableType: 'CLASSIC',
  minBet: 10, maxBet: 5000, dealerName: '', status: 1,
})

async function loadTables() {
  tableLoading.value = true
  try {
    const res = await baccaratApi.listTables({ pageNum: 1, pageSize: 100 })
    tables.value = res.data.data?.records || res.data.data || []
    if (!roundTableId.value && tables.value.length) {
      roundTableId.value = tables.value[0].tableId
    }
  } finally {
    tableLoading.value = false
  }
}

async function loadRounds() {
  if (!roundTableId.value) return
  roundLoading.value = true
  try {
    const res = await baccaratApi.listRounds({ tableId: roundTableId.value, limit: 50 })
    rounds.value = res.data.data || []
  } finally {
    roundLoading.value = false
  }
}

async function loadOrders() {
  orderLoading.value = true
  try {
    const res = await baccaratApi.listOrders(orderQuery)
    orders.value = res.data.data?.records || []
  } finally {
    orderLoading.value = false
  }
}

async function loadStats() {
  if (!statRange.value?.length) return
  statLoading.value = true
  try {
    const res = await baccaratApi.listStatistics({
      startDate: statRange.value[0],
      endDate: statRange.value[1],
    })
    stats.value = res.data.data || []
  } finally {
    statLoading.value = false
  }
}

async function runRisk() {
  riskLoading.value = true
  try {
    const res = await baccaratApi.evaluateRisk({
      userId: Number(riskForm.userId),
      amount: riskForm.amount,
      bizType: 'CASINO_BET',
    })
    riskResult.value = res.data.data
  } finally {
    riskLoading.value = false
  }
}

function openTableDialog(row) {
  if (row) {
    Object.assign(tableForm, {
      id: row.tableId, tableCode: row.tableCode, tableName: row.tableName,
      tableType: row.tableType, minBet: row.minBet, maxBet: row.maxBet,
      dealerName: row.dealerName, status: row.status,
    })
  } else {
    Object.assign(tableForm, {
      id: null, tableCode: '', tableName: '', tableType: 'CLASSIC',
      minBet: 10, maxBet: 5000, dealerName: '', status: 1,
    })
  }
  tableDialogVisible.value = true
}

async function saveTable() {
  tableSaving.value = true
  try {
    if (tableForm.id) {
      await baccaratApi.updateTable(tableForm.id, tableForm)
    } else {
      await baccaratApi.createTable(tableForm)
    }
    ElMessage.success('保存成功')
    tableDialogVisible.value = false
    await loadTables()
  } finally {
    tableSaving.value = false
  }
}

async function handleClose(row) {
  await ElMessageBox.confirm(`确认关闭桌台 ${row.tableName}？`, '提示')
  await baccaratApi.closeTable(row.tableId)
  ElMessage.success('已关闭')
  await loadTables()
}

onMounted(async () => {
  await loadTables()
  await loadRounds()
  await loadOrders()
})
</script>

<style scoped lang="scss">
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}
</style>
