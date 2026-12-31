<template>
  <div :class="['page', 'page--bg--light', 'flex-row', 'user-page--theme']">
    <UserSidebar
      ref="sidebar"
      v-model:expanded="sidebarExpanded"
      style="z-index: 200"
      :on-logout="logout"
    />
    <div class="user-layout">
      <ControlBar title="Profile" shadow>
        <template #left>
          <AwesomeButton
            icon="fa-solid fa-bars"
            label="Account"
            class="control-bar-button"
            :on-click="sidebar?.toggle"
            :hidden="sidebarExpanded && !isSidebarOverlay"
          />
        </template>
        <template #right>
          <AwesomeButton
            icon="fa-solid fa-right-from-bracket"
            class="control-bar-button"
            tooltip="Log out"
            tooltip-position="bottom-left"
            :on-click="logout"
          />
        </template>
      </ControlBar>
      <div class="user-content padding-auto scrollbar-hidden">
        <div class="user-main">
          <h2 class="select-text">Welcome aboard, {{ user?.name ?? 'Unknown' }}!</h2>
          <div class="select-text">{{ randomDayPhrase }}</div>
          <DeferredLoading :wait-for="userInfoAwait">
            <UserInfo :user="user" />
            <template #fallback>
              <UserInfoSkeleton />
            </template>
          </DeferredLoading>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import ControlBar from '@/shared/ui/layout/ControlBar.vue'
import DeferredLoading from '@/shared/ui/loading/DeferredLoading.vue'
import UserInfo from '@/features/user/UserInfo.vue'
import UserInfoSkeleton from '@/features/user/UserInfoSkeleton.vue'
import UserSidebar from '@/features/user/UserSidebar.vue'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { useLanguageStore } from '@/shared/language/language-store.ts'
import { storeToRefs } from 'pinia'
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { routeNames } from '@/router/route-names.ts'
import { waitUntilStoreLoaded } from '@/shared/pinia/wait-until-store-loaded.ts'

const authStore = useAuthStore()
const languageStore = useLanguageStore()
const router = useRouter()

const { user } = storeToRefs(authStore)

const sidebar = ref<InstanceType<typeof UserSidebar>>()
const sidebarExpanded = ref(false)
const isSidebarOverlay = computed(() => sidebar.value?.isOverlay ?? false)

const userInfoAwait = () => waitUntilStoreLoaded(languageStore)

const daysSinceRegistration = computed(() => {
  if (!user.value?.registeredAt) {
    return 0
  }

  const timeDifference = new Date().getTime() - user.value.registeredAt.getTime()
  return Math.floor(timeDifference / (1000 * 60 * 60 * 24))
})

const daysPhrases = [
  (days: string) =>
    `Floating in zero gravity for ${days} (and somehow still haven't lost your keys)`,
  (days: string) =>
    `You've been floating with us for ${days} - that's ${days} without doing laundry!`,
  (days: string) => `Floating majestically for ${days} (like a graceful space walrus)`,
  (days: string) =>
    `You've survived ${days} without a towel - impressive for a space traveler`,
  (days: string) => `${days} in space - congratulations, you're now 0.00001% closer to Mars`,
  (days: string) => `${days} in space - your Earth insurance probably doesn't cover this`,
]

const randomDayPhrase = computed(() => {
  const randomIndex = Math.floor(Math.random() * daysPhrases.length)
  const days = daysSinceRegistration.value
  return daysPhrases[randomIndex](days === 1 ? '1 day' : `${days} days`)
})

function logout() {
  router.push({ name: routeNames.logout })
}
</script>

<style scoped>
.user-page--theme {
  --u-page--icon--color: #6369d5;
}

.user-layout {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.user-content {
  flex: 1;
  min-height: 0;
  overflow-x: hidden;
  overflow-y: auto;
  overscroll-behavior: contain;
}

.user-main h2 {
  margin: 0;
  padding: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-main {
  width: 100%;
  max-width: 600px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
</style>
