import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import '@/styles/index.scss'

import App from '@/App.vue'
import router from '@/router'
import { setupRouterGuards } from '@/router/guards'
import { setupPermissionDirective } from '@/directives/permission'
import { useUserStore } from '@/stores/user'

const app = createApp(App)
const pinia = createPinia()

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(pinia)
app.use(router)

useUserStore(pinia).restoreFromStorage()
setupRouterGuards(router)
setupPermissionDirective(app)

app.use(ElementPlus, { locale: zhCn, size: 'default' })

document.documentElement.classList.add('dark')

app.mount('#app')
