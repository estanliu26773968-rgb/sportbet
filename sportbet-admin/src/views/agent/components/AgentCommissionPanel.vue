<template>
  <div>
    <OrderQueryBar
      :query="query"
      :loading="loading"
      :show-order-no="false"
      :show-status="false"
      :show-time-range="false"
      @search="handleSearch"
      @reset="handleReset"
    />

    <OrderSummaryTable
      :loading="loading"
      :records="records"
      :total="total"
      :page-num="query.pageNum"
      :page-size="query.pageSize"
      :show-win-amount="false"
      action-width="80"
      @page-change="onPageChange"
      @size-change="onSizeChange"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as agentApi from '@/api/agent'
import OrderQueryBar from '@/components/common/OrderQueryBar.vue'
import OrderSummaryTable from '@/components/common/OrderSummaryTable.vue'
import { buildOrderQueryParams, createOrderQuery } from '@/constants/orderStatus'

const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive(createOrderQuery())

async function fetchList() {
  loading.value = true
  try {
    const res = await agentApi.listAgentCommissions(buildOrderQueryParams(query, null))
    const data = res.data.data
    records.value = data?.records ?? []
    total.value = data?.total ?? 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  fetchList()
}

function handleReset() {
  Object.assign(query, createOrderQuery())
  fetchList()
}

function onPageChange(page) {
  query.pageNum = page
  fetchList()
}

function onSizeChange(size) {
  query.pageSize = size
  query.pageNum = 1
  fetchList()
}

onMounted(fetchList)
</script>
