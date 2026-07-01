import { createRouter, createWebHistory } from 'vue-router'

import { setupRouterGuards } from '@/router/guards'



const router = createRouter({

  history: createWebHistory(import.meta.env.BASE_URL),

  routes: [

    {

      path: '/',

      component: () => import('@/layouts/DefaultLayout.vue'),

      meta: { requiresAuth: true },

      children: [

        {

          path: '',

          name: 'Home',

          component: () => import('@/views/Home.vue'),

          meta: { title: '首页' },

        },

        {

          path: 'sports',

          name: 'Sports',

          component: () => import('@/views/Sports.vue'),

          meta: { title: '体育赛事' },

        },

        {

          path: 'casino',

          component: () => import('@/layouts/CasinoLayout.vue'),

          redirect: '/casino/slots',

          meta: { title: '娱乐场' },

          children: [

            {

              path: 'slots',

              name: 'CasinoSlots',

              component: () => import('@/views/casino/Slots.vue'),

              meta: { title: '老虎机' },

            },

            {

              path: 'slots/classic',

              name: 'CasinoReelSlot',

              component: () => import('@/views/casino/ReelSlot.vue'),

              meta: { title: '经典老虎机' },

            },

            {

              path: 'live',

              name: 'CasinoLive',

              component: () => import('@/views/casino/LiveCasino.vue'),

              meta: { title: '真人娱乐场' },

            },

            {

              path: 'baccarat',

              name: 'CasinoBaccarat',

              component: () => import('@/views/casino/Baccarat.vue'),

              meta: { title: '百家乐' },

            },

            {

              path: 'baccarat/play/:tableId',

              name: 'BaccaratPlay',

              component: () => import('@/views/casino/BaccaratPlay.vue'),

              meta: { title: '百家乐桌台' },

            },

            {

              path: 'blackjack',

              name: 'CasinoBlackjack',

              component: () => import('@/views/casino/Blackjack.vue'),

              meta: { title: '21点' },

            },

            {

              path: 'blackjack/play/:tableId',

              name: 'BlackjackPlay',

              component: () => import('@/views/casino/BlackjackPlay.vue'),

              meta: { title: '21点桌台' },

            },

            {

              path: 'roulette',

              name: 'CasinoRoulette',

              component: () => import('@/views/casino/Roulette.vue'),

              meta: { title: '轮盘' },

            },

            {

              path: 'roulette/play/:tableId',

              name: 'RoulettePlay',

              component: () => import('@/views/casino/RoulettePlay.vue'),

              meta: { title: '轮盘桌台' },

            },

            {

              path: 'dragontiger',

              name: 'CasinoDragonTiger',

              component: () => import('@/views/casino/DragonTiger.vue'),

              meta: { title: '龙虎' },

            },

            {

              path: 'dragontiger/play/:tableId',

              name: 'DragonTigerPlay',

              component: () => import('@/views/casino/DragonTigerPlay.vue'),

              meta: { title: '龙虎桌台' },

            },

            {

              path: 'new',

              name: 'CasinoNew',

              component: () => import('@/views/casino/NewGames.vue'),

              meta: { title: '新游戏' },

            },

          ],

        },

        {

          path: 'promotions',

          component: () => import('@/layouts/CasinoLayout.vue'),

          children: [

            {

              path: '',

              name: 'Promotions',

              component: () => import('@/views/promotions/Promotions.vue'),

              meta: { title: '促销活动' },

            },

          ],

        },

        {

          path: 'vip',

          component: () => import('@/layouts/CasinoLayout.vue'),

          children: [

            {

              path: '',

              name: 'VipClub',

              component: () => import('@/views/vip/VipClub.vue'),

              meta: { title: 'VIP俱乐部' },

            },

          ],

        },

        {

          path: 'lottery',

          name: 'Lottery',

          component: () => import('@/views/lottery/LotteryCenter.vue'),

          meta: { title: '彩票' },

        },

        {

          path: 'wallet',

          name: 'Wallet',

          component: () => import('@/views/Wallet.vue'),

          meta: { title: '钱包' },

        },

        {

          path: 'pay/mock',

          name: 'MockPaymentGateway',

          component: () => import('@/views/payment/MockPay.vue'),

          meta: { title: '模拟支付' },

        },

        {

          path: 'wallet/mock-pay',

          redirect: (to) => ({
            path: '/pay/mock',
            query: {
              orderNo: to.query.orderNo,
              amount: to.query.amount,
              channel: to.query.channel || to.query.channelCode,
              channelOrderNo: to.query.channelOrderNo,
              payUrl: to.query.payUrl,
              expireAt: to.query.expireAt,
            },
          }),

        },

        {

          path: 'orders',

          name: 'Orders',

          component: () => import('@/views/Orders.vue'),

          meta: { title: '注单记录' },

        },

        {

          path: 'agent',

          name: 'Agent',

          component: () => import('@/views/agent/Agent.vue'),

          meta: { title: '代理收益' },

        },

        {

          path: 'profile',

          name: 'Profile',

          component: () => import('@/views/profile/Profile.vue'),

          meta: { title: '个人中心' },

        },

        {

          path: 'profile/report',

          name: 'PersonalReport',

          component: () => import('@/views/profile/report/index.vue'),

          meta: { title: '个人报表' },

        },

      ],

    },

    {

      path: '/login',

      name: 'Login',

      component: () => import('@/views/auth/Login.vue'),

      meta: { public: true },

    },

    {

      path: '/register',

      name: 'Register',

      component: () => import('@/views/auth/Register.vue'),

      meta: { public: true },

    },

  ],

})



setupRouterGuards(router)



export default router

