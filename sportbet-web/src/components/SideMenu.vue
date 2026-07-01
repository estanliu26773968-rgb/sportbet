<template>

  <nav class="side-menu">

    <template v-for="item in menuItems" :key="item.path">

      <div v-if="item.children" class="menu-group">

        <button

          type="button"

          class="menu-item menu-item--toggle"

          :class="{ 'is-expanded': casinoExpanded }"

          @click="toggleCasino"

        >

          <span class="menu-icon">{{ item.icon }}</span>

          <span class="menu-label">{{ item.label }}</span>

          <span class="menu-chevron">▾</span>

        </button>



        <div v-show="casinoExpanded" class="menu-children">

          <router-link

            v-for="child in item.children"

            :key="child.path"

            :to="child.path"

            class="menu-item menu-item--child"

          >

            <span class="menu-icon">{{ child.icon }}</span>

            <span class="menu-label">{{ child.label }}</span>

          </router-link>

        </div>

      </div>



      <router-link

        v-else

        :to="item.path"

        class="menu-item"

        :class="{ 'menu-item--root': item.path === '/' }"

      >

        <span class="menu-icon">{{ item.icon }}</span>

        <span class="menu-label">{{ item.label }}</span>

      </router-link>

    </template>

  </nav>

</template>



<script setup>

import { ref, watch } from 'vue'

import { useRoute } from 'vue-router'

import { CASINO_SUB_NAV } from '@/constants/casino'



const route = useRoute()

const casinoExpanded = ref(isCasinoRoute(route.path))



const menuItems = [

  { label: '首页', path: '/', icon: '⌂' },

  { label: '体育赛事', path: '/sports', icon: '⚽' },

  {

    label: '娱乐场',

    path: '/casino/slots',

    icon: '♠',

    children: CASINO_SUB_NAV,

  },

  { label: '彩票', path: '/lottery', icon: '🎱' },

  { label: '钱包', path: '/wallet', icon: '¥' },

  { label: '注单', path: '/orders', icon: '☰' },

  { label: '代理', path: '/agent', icon: '◈' },

  { label: '个人中心', path: '/profile', icon: '◎' },

]



function isCasinoRoute(path) {

  return path.startsWith('/casino') || path.startsWith('/promotions') || path.startsWith('/vip')

}



function toggleCasino() {

  casinoExpanded.value = !casinoExpanded.value

}



watch(

  () => route.path,

  (path) => {

    if (isCasinoRoute(path)) {

      casinoExpanded.value = true

    }

  },

  { immediate: true },

)

</script>



<style scoped lang="scss">

.side-menu {

  display: flex;

  flex-direction: column;

  gap: 4px;

  padding: 12px 10px;

}



.menu-group {

  display: flex;

  flex-direction: column;

  gap: 2px;

}



.menu-item {

  display: flex;

  align-items: center;

  gap: 10px;

  padding: 10px 12px;

  border-radius: var(--border-radius);

  color: var(--text-secondary);

  text-decoration: none;

  border: none;

  background: transparent;

  width: 100%;

  text-align: left;

  cursor: pointer;

  transition: color 0.2s, background 0.2s;



  &:hover {

    color: var(--text-primary);

    background: var(--bg-hover);

  }



  &.router-link-active:not(.menu-item--root),

  &.router-link-exact-active.menu-item--root {

    color: var(--text-primary);

    background: var(--bg-elevated);

    box-shadow: inset 3px 0 0 var(--color-success);

  }

}



.menu-item--toggle.is-expanded,

.menu-item--child.router-link-active {

  color: var(--text-primary);

}



.menu-item--child {

  padding-left: 28px;

  font-size: 13px;

}



.menu-chevron {

  margin-left: auto;

  font-size: 12px;

  transition: transform 0.2s;

}



.menu-item--toggle.is-expanded .menu-chevron {

  transform: rotate(180deg);

}



.menu-icon {

  width: 20px;

  text-align: center;

  font-size: 14px;

  opacity: 0.85;

}



.menu-label {

  font-size: 14px;

  font-weight: 500;

}

</style>


