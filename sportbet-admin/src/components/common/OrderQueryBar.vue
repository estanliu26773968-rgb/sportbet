<template>
  <el-form :model="query" inline class="search-form" @submit.prevent="$emit('search')">
    <el-form-item v-if="showOrderNo" label="订单号">
      <el-input
        v-model="query.orderNo"
        placeholder="订单号"
        clearable
        style="width: 180px"
        @keyup.enter="$emit('search')"
      />
    </el-form-item>
    <el-form-item v-if="showUserId" label="用户ID">
      <el-input
        v-model="query.userId"
        placeholder="用户ID"
        clearable
        style="width: 140px"
        @keyup.enter="$emit('search')"
      />
    </el-form-item>
    <el-form-item v-if="showStatus" label="状态">
      <el-select
        v-model="query.status"
        placeholder="全部"
        clearable
        style="width: 130px"
      >
        <el-option
          v-for="item in statusOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </el-select>
    </el-form-item>
    <el-form-item v-if="showTimeRange" label="时间范围">
      <el-date-picker
        v-model="timeRangeModel"
        type="datetimerange"
        range-separator="至"
        start-placeholder="开始"
        end-placeholder="结束"
        value-format="YYYY-MM-DDTHH:mm:ss"
        style="width: 360px"
      />
    </el-form-item>
    <el-form-item>
      <el-button type="primary" :loading="loading" @click="$emit('search')">查询</el-button>
      <el-button @click="$emit('reset')">重置</el-button>
      <slot name="extra" />
    </el-form-item>
  </el-form>
</template>

<script setup>
const timeRangeModel = defineModel('timeRange', { type: Array, default: null })

defineProps({
  query: { type: Object, required: true },
  loading: { type: Boolean, default: false },
  showOrderNo: { type: Boolean, default: true },
  showUserId: { type: Boolean, default: true },
  showStatus: { type: Boolean, default: true },
  showTimeRange: { type: Boolean, default: true },
  statusOptions: { type: Array, default: () => [] },
})

defineEmits(['search', 'reset'])
</script>
