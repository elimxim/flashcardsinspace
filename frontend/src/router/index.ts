import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore, UserRole } from '@/shared/auth/auth-store.ts'
import { storeToRefs } from 'pinia'
import HomePage from '@/features/site/HomePage.vue'
import ControlPanelPage from '@/features/control-panel/ControlPanelPage.vue'
import FlashcardsGalleryPage from '@/features/gallery/FlashcardsGalleryPage.vue'
import WaitingRoomPage from '@/features/gallery/waiting-room/WaitingRoomPage.vue'
import GetHelpPage from '@/features/site/GetHelpPage.vue'
import EmotionalSupportPage from '@/features/site/EmotionalSupportPage.vue'
import WebsiteGuidePage from '@/features/site/WebsiteGuidePage.vue'
import BakeryPage from '@/features/site/BakeryPage.vue'
import UserPage from '@/features/user/UserPage.vue'
import SignupPage from '@/features/auth/SignupPage.vue'
import LoginPage from '@/features/auth/LoginPage.vue'
import LogoutPage from '@/features/auth/LogoutPage.vue'
import PasswordResetPage from '@/features/auth/PasswordResetPage.vue'
import EmailConfirmationPage from '@/features/auth/EmailConfirmationPage.vue'
import ReviewRoutingPage from '@/features/review/ReviewRoutingPage.vue'
import CodeVerificationPage from '@/features/auth/CodeVerificationPage.vue'
import EmailChangePage from '@/features/auth/EmailChangePage.vue'
import { toLearningStages } from '@/features/flashcards/flashcard-stages.ts'
import { routeNames } from '@/router/route-names.ts'
import { parseNumber, parseNumberList } from '@/router/query-params.ts'
import { parseVerificationType } from '@/shared/auth/auth-logic.ts'
import { loadUserSignedUpFromCookies } from '@/shared/auth/cookies.ts'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: routeNames.home,
    component: HomePage,
    beforeEnter: () => {
      if (useAuthStore().isAuthenticated) {
        return { name: routeNames.controlPanel }
      }
    },
  },
  {
    path: '/control-panel',
    name: routeNames.controlPanel,
    component: ControlPanelPage,
    meta: {
      title: 'Control Panel',
      requiresAuth: true,
      requiresEmailVerified: true,
    },
  },
  {
    path: '/flashcards-gallery',
    name: routeNames.flashcardsGallery,
    component: FlashcardsGalleryPage,
    meta: {
      title: 'Flashcards Gallery',
      requiresAuth: true,
      requiresEmailVerified: true,
    },
  },
  {
    path: '/waiting-room',
    name: routeNames.waitingRoom,
    component: WaitingRoomPage,
    meta: {
      title: 'Waiting Room',
      requiresAuth: true,
      requiresEmailVerified: true,
    },
  },
  {
    path: '/get-help',
    name: routeNames.getHelp,
    component: GetHelpPage,
    meta: { title: 'Get Help' },
  },
  {
    path: '/website-guide',
    name: routeNames.websiteGuide,
    component: WebsiteGuidePage,
    meta: { title: 'In-Depth Tutorial' },
  },
  {
    path: '/emotional-support',
    name: routeNames.emotionalSupport,
    component: EmotionalSupportPage,
    meta: { title: 'Emotional Support' },
  },
  {
    path: '/user',
    name: routeNames.user,
    component: UserPage,
    meta: {
      title: 'Profile',
      requiresAuth: true,
      requiresEmailVerified: true,
    },
  },
  {
    path: '/signup',
    name: routeNames.signup,
    component: SignupPage,
    meta: { title: 'Sign Up' },
  },
  {
    path: '/login',
    name: routeNames.login,
    component: LoginPage,
    meta: { title: 'Log In' },
  },
  {
    path: '/logout',
    name: routeNames.logout,
    component: LogoutPage,
    meta: { title: 'Log Out' },
  },
  {
    path: '/password-reset',
    name: routeNames.passwordReset,
    component: PasswordResetPage,
    meta: { title: 'Reset Password' },
  },
  {
    path: '/email-confirmation',
    name: routeNames.emailConfirmation,
    component: EmailConfirmationPage,
    meta: { title: 'Confirm Email' },
  },
  {
    path: '/review',
    name: routeNames.review,
    component: ReviewRoutingPage,
    props: (route) => ({
      sessionType: route.query.sessionType,
      sessionId: parseNumber(route.query.sessionId),
      stages: toLearningStages(route.query.stages),
      reversed: route.query.reversed === 'true',
      flashcardIds: parseNumberList(route.query.flashcardIds),
      returnTo: parseRouteName(route.query.returnTo),
    }),
    meta: {
      title: 'Review',
      requiresAuth: true,
      requiresEmailVerified: true,
    },
  },
  {
    path: '/code-verification',
    name: routeNames.codeVerification,
    component: CodeVerificationPage,
    props: (route) => ({
      type: parseVerificationType(route.query.type),
    }),
    meta: { title: 'Verify Code' },
  },
  {
    path: '/email-change',
    name: routeNames.emailChange,
    component: EmailChangePage,
    meta: { title: 'Change Email', requiresAuth: true },
  },
  {
    path: '/bakery',
    name: routeNames.bakery,
    component: BakeryPage,
    meta: {
      title: 'Bakery',
      requiresAuth: true,
      requiresEmailVerified: true,
      requiresRole: UserRole.COMMANDER,
    },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const authStore = useAuthStore()
  const { isAuthenticated, isEmailVerified } = storeToRefs(authStore)

  if (to.meta.requiresAuth) {
    if (!isAuthenticated.value) {
      return loadUserSignedUpFromCookies()
        ? { name: routeNames.login }
        : { name: routeNames.signup }
    }
    if (to.meta.requiresEmailVerified && !isEmailVerified.value) {
      return { name: routeNames.codeVerification }
    }
    if (to.meta.requiresRole && !authStore.hasAccess(to.meta.requiresRole as UserRole)) {
      return { name: routeNames.controlPanel }
    }
    // only an email that is not verified yet can be changed
    if (to.name === routeNames.emailChange && isEmailVerified.value) {
      return { name: routeNames.user }
    }
    return
  }

  // auth is not required below

  // goes directly to login/signup/password reset pages
  if (
    to.name === routeNames.login ||
    to.name === routeNames.signup ||
    to.name === routeNames.emailConfirmation ||
    to.name === routeNames.passwordReset
  ) {
    if (!isAuthenticated.value) return
    return isEmailVerified.value ? { name: routeNames.user } : { name: routeNames.codeVerification }
  }

  // goes directly to code verification page
  if (to.name === routeNames.codeVerification && isEmailVerified.value) {
    return { name: routeNames.user }
  }

  // other pages are accessible
})

const SITE_NAME = 'Flashcards in Space'
const DEFAULT_TITLE = document.title

router.afterEach((to) => {
  const title = to.meta.title as string | undefined
  document.title = title ? `${title} | ${SITE_NAME}` : DEFAULT_TITLE
})

export default router

function isOnAuthPage() {
  return (
    router.currentRoute.value.name === routeNames.login ||
    router.currentRoute.value.name === routeNames.signup
  )
}

export async function redirectToLoginPage() {
  if (!isOnAuthPage()) {
    await router.push({ name: routeNames.login })
  }
}

function parseRouteName(value: unknown): string | undefined {
  const names: unknown[] = Object.values(routeNames)
  return names.includes(value) ? (value as string) : undefined
}
