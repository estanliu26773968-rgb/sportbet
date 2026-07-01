import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'

import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import '@/styles/index.scss'

import App from '@/App.vue'
import router from '@/router'
import { setupRequest } from '@/utils/request'
import { useUserStore } from '@/stores/user'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)

useUserStore(pinia).restoreFromStorage()
app.use(ElementPlus, { locale: zhCn, size: 'default' })

setupRequest(app)

document.documentElement.classList.add('dark')

app.mount('#app')
