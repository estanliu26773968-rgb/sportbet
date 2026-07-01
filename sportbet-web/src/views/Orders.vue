<template>
  <div class="orders-page">
    <header class="page-header">
      <h1 class="page-title">注单记录</h1>
      <p class="page-desc">查看体育、娱乐场与彩票投注订单及结算状态</p>
    </header>

    <div class="orders-card">
      <el-tabs v-model="activeTab" class="orders-tabs">
        <el-tab-pane label="体育注单" name="sports">
          <SportsOrderTable
            ref="sportsTableRef"
            @view-detail="(orderNo) => openDetail('sports', orderNo)"
          />
        </el-tab-pane>
        <el-tab-pane label="娱乐场注单" name="casino">
          <CasinoOrderTable
            ref="casinoTableRef"
            @view-detail="(orderNo) => openDetail('casino', orderNo)"
          />
        </el-tab-pane>
        <el-tab-pane label="彩票注单" name="lottery">
          <LotteryOrderTable
            ref="lotteryTableRef"
            @view-detail="(orderNo) => openDetail('lottery', orderNo)"
            @cancel-chase="handleCancelChase"
          />
        </el-tab-pane>
      </el-tabs>
    </div>

    <OrderDetailDialog
      v-model="detailVisible"
      :type="detailType"
      :order-no="detailOrderNo"
    />
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as lotteryApi from '@/api/lottery'
import CasinoOrderTable from '@/components/orders/CasinoOrderTable.vue'
import LotteryOrderTable from '@/components/lottery/LotteryOrderTable.vue'
import OrderDetailDialog from '@/components/orders/OrderDetailDialog.vue'
import SportsOrderTable from '@/components/orders/SportsOrderTable.vue'

const route = useRoute()

const activeTab = ref('sports')
const detailVisible = ref(false)
const detailType = ref('sports')
const detailOrderNo = ref('')
const sportsTableRef = ref()
const casinoTableRef = ref()
const lotteryTableRef = ref()

function openDetail(type, orderNo) {
  detailType.value = type
  detailOrderNo.value = orderNo
  detailVisible.value = true
}

async function handleCancelChase(chaseNo) {
  await ElMessageBox.confirm(`确认取消追号 ${chaseNo}？`, '取消追号', { type: 'warning' })
  await lotteryApi.cancelChase({ chaseNo })
  ElMessage.success('追号已取消')
  lotteryTableRef.value?.refresh()
}

watch(
  () => route.query.tab,
  (tab) => {
    if (tab === 'casino' || tab === 'sports' || tab === 'lottery') {
      activeTab.value = tab
    }
  },
  { immediate: true },
)
</script>

<style scoped lang="scss">
.orders-page {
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

.orders-card {
  padding: 16px 20px 20px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
}

.orders-tabs {
  :deep(.el-tabs__header) {
    margin-bottom: 16px;
  }

  :deep(.el-tabs__item) {
    color: var(--text-secondary);
  }

  :deep(.el-tabs__item.is-active) {
    color: var(--color-success);
  }

  :deep(.el-tabs__active-bar) {
    background-color: var(--color-success);
  }
}
</style>
