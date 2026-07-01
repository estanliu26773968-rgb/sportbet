<template>

  <div class="casino-page">

    <header class="page-header">

      <h1 class="page-title">轮盘</h1>

      <p class="page-desc">欧洲轮盘与美式轮盘桌台</p>

    </header>



    <section class="filter-bar">

      <button

        v-for="variant in variants"

        :key="variant.code"

        type="button"

        class="filter-chip"

        :class="{ 'is-active': activeVariant === variant.code }"

        @click="activeVariant = variant.code"

      >

        {{ variant.label }}

      </button>

    </section>



    <section v-loading="loading" class="page-section">

      <div class="section-header">

        <h2>{{ activeVariantLabel }}</h2>

        <span class="section-count">共 {{ displayTables.length }} 桌</span>

      </div>



      <div v-if="displayTables.length" class="table-grid">

        <CasinoTableCard

          v-for="table in displayTables"

          :key="table.tableId"

          :table="table"

          @enter="enterTable"

        />

      </div>

      <DevPanel

        v-else-if="!loading && rouletteTables.length"

        title="轮盘类型区分开发中"

        description="当前桌台列表未返回轮盘变体字段，暂无法按欧洲/美式精确筛选。"

      />

      <el-empty v-else-if="!loading" description="暂无轮盘桌台数据" />

    </section>

  </div>

</template>



<script setup>

import { computed, onMounted, ref } from 'vue'

import { useRouter } from 'vue-router'

import CasinoTableCard from '@/components/casino/CasinoTableCard.vue'

import DevPanel from '@/components/casino/DevPanel.vue'

import { ROULETTE_VARIANTS } from '@/constants/casino'

import { useCasinoTables } from '@/composables/useCasinoTables'



const router = useRouter()

const { loading, fetchTables, filterByGameType } = useCasinoTables()

const activeVariant = ref('ALL')



const variants = [{ code: 'ALL', label: '全部轮盘' }, ...ROULETTE_VARIANTS]



const rouletteTables = computed(() => filterByGameType('ROULETTE'))



const activeVariantLabel = computed(() => {

  return variants.find((item) => item.code === activeVariant.value)?.label || '轮盘桌台'

})



const displayTables = computed(() => {

  if (activeVariant.value === 'ALL') {

    return rouletteTables.value

  }

  const variant = ROULETTE_VARIANTS.find((item) => item.code === activeVariant.value)

  if (!variant) {

    return rouletteTables.value

  }

  const matched = rouletteTables.value.filter((table) => variant.match(table))

  return matched.length ? matched : rouletteTables.value

})



function enterTable(table) {

  router.push({ name: 'RoulettePlay', params: { tableId: table.tableId } })

}



onMounted(fetchTables)

</script>



<style scoped lang="scss">

@import '@/styles/casino-page.scss';

</style>


