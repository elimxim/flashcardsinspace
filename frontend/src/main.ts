import '@/styles/index.css'
import App from '@/App.vue'
import router, { redirectToLoginPage } from '@/router'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { FontAwesomeIcon } from '@fortawesome/vue-fontawesome'
import { applyFaSolidIcons } from '@/shared/ui/fa-icons/fa-solid.ts'
import { applyFaRegularIcons } from '@/shared/ui/fa-icons/fa-regular.ts'
import { setSessionExpiredHandler } from '@/shared/api/token-refresh.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { onSessionChangedInAnotherTab } from '@/shared/auth/session-broadcast.ts'
import { whoAmI } from '@/shared/auth/auth-logic.ts'
import { PiniaResetPlugin, resetAllPiniaStores } from '@/shared/pinia/pinia-reset-plugin.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'

declare global {
  interface Window {
    loaderTimerId?: number
    loaderAppearedAt?: number
  }
}

async function bootstrap() {
  const loader = document.getElementById('initial-loader')
  const loaderAppearedAt = window.loaderAppearedAt

  applyFaRegularIcons()
  applyFaSolidIcons()

  setSessionExpiredHandler(async () => {
    await redirectToLoginPage()
    resetAllPiniaStores()
    useSpaceToaster().bakeError(userApiErrors.AUTH_EXPIRED)
  })

  onSessionChangedInAnotherTab((userId) => {
    const user = useAuthStore().user
    if (!user || user.id === userId) return
    if (userId === null) {
      window.location.reload()
    } else {
      window.location.href = '/'
    }
  })

  const app = createApp(App)
  app.component('FontAwesomeIcon', FontAwesomeIcon)

  const pinia = createPinia()
  pinia.use(PiniaResetPlugin)
  app.use(pinia)

  let serverReached = true
  try {
    await whoAmI()
  } catch (error) {
    serverReached = false
    Log.info(LogTag.SYSTEM, 'Could not determine user status', error)
  }

  app.use(router)

  if (loader && loaderAppearedAt) {
    clearTimeout(window.loaderTimerId)
    const loaderDuration = performance.now() - loaderAppearedAt
    const remainingTime = Math.max(0, 1000 - loaderDuration)
    // wait for at least 200ms (transition) + 800ms to avoid layout blink
    await new Promise((resolve) => setTimeout(resolve, remainingTime))
    loader.classList.remove('visible')
    // wait for 200ms (transition) before mounting the app
    await new Promise((resolve) => setTimeout(resolve, 200))
  }

  app.mount('#app')
  if (!serverReached) useSpaceToaster().bakeError(userApiErrors.DATA_LOADING)
  Log.log(LogTag.SYSTEM, 'App mounted to #app')
  loader?.remove()
}

await bootstrap()
