<template>

  <div>

    <div class="table-toolbar">

      <el-button v-if="userStore.canWrite" type="primary" @click="openCreate">新增渠道</el-button>

      <el-button :loading="loading" @click="fetchList">刷新</el-button>

      <span class="total-text">共 {{ records.length }} 个渠道</span>

    </div>



    <el-table v-loading="loading" :data="sortedRecords" stripe border>

      <el-table-column prop="sortOrder" label="排序" width="70" align="center" />

      <el-table-column prop="channelCode" label="编码" width="100" />

      <el-table-column prop="channelName" label="名称" min-width="120" />

      <el-table-column prop="channelTypeDesc" label="类型" width="100" />

      <el-table-column prop="direction" label="方向" width="70" />

      <el-table-column prop="feeRate" label="费率" width="90">

        <template #default="{ row }">{{ formatRate(row.feeRate) }}</template>

      </el-table-column>

      <el-table-column label="限额" min-width="160">

        <template #default="{ row }">

          {{ formatMoney(row.minAmount) }} ~ {{ formatMoney(row.maxAmount) }}

        </template>

      </el-table-column>

      <el-table-column label="启用" width="90" align="center">

        <template #default="{ row }">

          <el-switch

            v-if="userStore.canWrite"

            :model-value="row.status === 1"

            :loading="row._toggling"

            @change="(val) => handleStatusToggle(row, val)"

          />

          <el-tag v-else :type="row.status === 1 ? 'success' : 'danger'" size="small">

            {{ row.statusDesc }}

          </el-tag>

        </template>

      </el-table-column>

      <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />

      <el-table-column prop="apiKeyMasked" label="API Key" min-width="100" />

      <el-table-column label="操作" width="90" fixed="right">

        <template #default="{ row }">

          <el-button v-if="userStore.canWrite" link type="primary" @click="openEdit(row)">编辑</el-button>

          <span v-else class="readonly-hint">只读</span>

        </template>

      </el-table-column>

    </el-table>



    <el-dialog v-model="dialogVisible" :title="form.channelId ? '编辑渠道' : '新增渠道'" width="640px" destroy-on-close>

      <el-form :model="form" label-width="100px">

        <el-form-item label="渠道编码" required>

          <el-input v-model="form.channelCode" :disabled="!!form.channelId" />

        </el-form-item>

        <el-form-item label="渠道名称" required>

          <el-input v-model="form.channelName" />

        </el-form-item>

        <el-form-item label="渠道类型" required>

          <el-select v-model="form.channelType" style="width: 200px">

            <el-option

              v-for="item in PAYMENT_CHANNEL_TYPE_OPTIONS"

              :key="item.value"

              :label="item.label"

              :value="item.value"

            />

          </el-select>

        </el-form-item>

        <el-form-item label="方向" required>

          <el-select v-model="form.direction" style="width: 200px">

            <el-option

              v-for="item in PAYMENT_DIRECTION_OPTIONS"

              :key="item.value"

              :label="item.label"

              :value="item.value"

            />

          </el-select>

        </el-form-item>

        <el-form-item label="商户号">

          <el-input v-model="form.merchantId" />

        </el-form-item>

        <el-form-item label="API Key">

          <el-input v-model="form.apiKey" placeholder="留空则不修改" />

        </el-form-item>

        <el-form-item label="回调地址">

          <el-input v-model="form.callbackUrl" />

        </el-form-item>

        <el-form-item label="结算类型" required>

          <el-input v-model="form.settlementType" style="width: 200px" />

        </el-form-item>

        <el-form-item label="费率">

          <el-input-number v-model="form.feeRate" :min="0" :max="1" :step="0.0001" :precision="4" controls-position="right" style="width: 200px" />

        </el-form-item>

        <el-form-item label="最小金额">

          <el-input-number v-model="form.minAmount" :min="0" :precision="2" controls-position="right" style="width: 200px" />

        </el-form-item>

        <el-form-item label="最大金额">

          <el-input-number v-model="form.maxAmount" :min="0" :precision="2" controls-position="right" style="width: 200px" />

        </el-form-item>

        <el-form-item label="排序">

          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" controls-position="right" style="width: 200px" />

        </el-form-item>

        <el-form-item label="启用">

          <el-switch v-model="form.enabled" active-text="启用" inactive-text="禁用" />

        </el-form-item>

        <el-form-item label="备注">

          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" show-word-limit />

        </el-form-item>

      </el-form>

      <template #footer>

        <el-button @click="dialogVisible = false">取消</el-button>

        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>

      </template>

    </el-dialog>

  </div>

</template>



<script setup>

import { computed, onMounted, reactive, ref } from 'vue'

import { ElMessage } from 'element-plus'

import * as systemApi from '@/api/system'

import {

  PAYMENT_CHANNEL_TYPE_OPTIONS,

  PAYMENT_DIRECTION_OPTIONS,

  createPaymentChannelForm,

} from '@/constants/systemConfig'

import { useUserStore } from '@/stores/user'

import { formatMoney } from '@/utils/format'

import { buildPaymentChannelExtra, parsePaymentChannelExtra } from '@/utils/systemConfigMapper'



const userStore = useUserStore()

const loading = ref(false)

const submitting = ref(false)

const records = ref([])

const dialogVisible = ref(false)

const form = reactive(createPaymentChannelForm())



const sortedRecords = computed(() =>

  [...records.value].sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0)),

)



function formatRate(rate) {

  if (rate == null) return '—'

  return `${(Number(rate) * 100).toFixed(2)}%`

}



function enrichRow(row) {

  const extra = parsePaymentChannelExtra(row.configJson)

  return {

    ...row,

    sortOrder: extra.sortOrder,

    remark: extra.remark,

    _toggling: false,

  }

}



async function fetchList() {

  loading.value = true

  try {

    const res = await systemApi.listPaymentChannels()

    records.value = (res.data.data ?? []).map(enrichRow)

  } finally {

    loading.value = false

  }

}



function openCreate() {

  Object.assign(form, createPaymentChannelForm(), { enabled: true })

  dialogVisible.value = true

}



function openEdit(row) {

  const extra = parsePaymentChannelExtra(row.configJson)

  Object.assign(form, createPaymentChannelForm(), {

    channelId: row.channelId,

    channelCode: row.channelCode,

    channelName: row.channelName,

    channelType: row.channelType,

    direction: row.direction,

    merchantId: row.merchantId || '',

    callbackUrl: row.callbackUrl || '',

    settlementType: row.settlementType || 'T0',

    feeRate: row.feeRate != null ? Number(row.feeRate) : 0,

    minAmount: row.minAmount != null ? Number(row.minAmount) : null,

    maxAmount: row.maxAmount != null ? Number(row.maxAmount) : null,

    status: row.status ?? 1,

    enabled: row.status === 1,

    sortOrder: extra.sortOrder,

    remark: extra.remark,

    apiKey: '',

  })

  dialogVisible.value = true

}



function buildPayload() {

  return {

    channelId: form.channelId,

    channelCode: form.channelCode.trim(),

    channelName: form.channelName.trim(),

    channelType: form.channelType,

    direction: form.direction,

    merchantId: form.merchantId || null,

    callbackUrl: form.callbackUrl || null,

    settlementType: form.settlementType,

    feeRate: form.feeRate != null ? Number(form.feeRate) : 0,

    minAmount: form.minAmount != null ? Number(form.minAmount) : null,

    maxAmount: form.maxAmount != null ? Number(form.maxAmount) : null,

    status: form.enabled ? 1 : 0,

    configJson: JSON.stringify(buildPaymentChannelExtra(form.sortOrder, form.remark)),

    ...(form.apiKey ? { apiKey: form.apiKey } : {}),

  }

}



async function handleSubmit() {

  submitting.value = true

  try {

    const res = await systemApi.savePaymentChannel(buildPayload())

    ElMessage.success(res.data.data?.message || '保存成功')

    dialogVisible.value = false

    fetchList()

  } finally {

    submitting.value = false

  }

}



async function handleStatusToggle(row, enabled) {

  row._toggling = true

  try {

    const extra = parsePaymentChannelExtra(row.configJson)

    const res = await systemApi.savePaymentChannel({

      channelId: row.channelId,

      channelCode: row.channelCode,

      channelName: row.channelName,

      channelType: row.channelType,

      direction: row.direction,

      merchantId: row.merchantId || null,

      callbackUrl: row.callbackUrl || null,

      settlementType: row.settlementType || 'T0',

      feeRate: row.feeRate != null ? Number(row.feeRate) : 0,

      minAmount: row.minAmount != null ? Number(row.minAmount) : null,

      maxAmount: row.maxAmount != null ? Number(row.maxAmount) : null,

      status: enabled ? 1 : 0,

      configJson: JSON.stringify(buildPaymentChannelExtra(extra.sortOrder, extra.remark)),

    })

    ElMessage.success(res.data.data?.message || '状态已更新')

    fetchList()

  } finally {

    row._toggling = false

  }

}



onMounted(fetchList)

</script>



<style scoped lang="scss">

.table-toolbar {

  display: flex;

  align-items: center;

  gap: 12px;

  margin-bottom: 12px;

}

.total-text {

  color: var(--text-secondary);

  font-size: 13px;

}

.readonly-hint {

  color: var(--text-secondary);

  font-size: 12px;

}

</style>


