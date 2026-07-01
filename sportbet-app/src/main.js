import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import {
  initPlatform,
  uniPlatform,
  useUserStore,
  setupSportbetAuth,
} from '@sportbet/shared'

export function createApp() {
  initPlatform(uniPlatform)

  const app = createSSRApp(App)
  const pinia = createPinia()
  app.use(pinia)

  const userStore = useUserStore()
  setupSportbetAuth(userStore)

  return {
    app,
    pinia,
  }
}
