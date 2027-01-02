<template>
  <nav class="navbar navbar--theme">
    <Starfield twinkle :density="40" :star-size="1.6" vertical-drift="2px" />
    <div class="nav-logo-container">
      <SmartPicture
        class="nav-logo"
        base="images/rockets/original"
        alt="🚀"
        :formats="['webp']"
        fallback-ext="png"
        :dimensions="{ width: iconSize, height: iconSize }"
        fetch-priority="auto"
        non-interactive
        hero
        dpr
      />
      <div role="button" class="nav-text nav-text--title" @click="navigateToControlPanel">
        Flashcards in&nbsp;Space
      </div>
    </div>

    <div class="nav-items">
      <transition name="pop" mode="out-in">
        <div v-if="showIcons" key="icon" class="nav-item-icon">
          <AwesomeButton
            v-if="isAuthenticated"
            class="navigation-button"
            icon="fa-solid fa-rocket"
            label="Control Panel"
            :on-click="navigateToControlPanel"
            :active="controlPanelActive"
            :scale-factor="1.2"
            fill-space
            square
          />
          <AwesomeButton
            v-else
            class="navigation-button"
            icon="fa-solid fa-house"
            label="Home"
            :on-click="navigateToHome"
            :active="homeActive"
            :scale-factor="1.2"
            fill-space
            square
          />
        </div>
        <div v-else key="text" class="nav-item-text">
          <div
            role="button"
            class="nav-text nav-text--item"
            :class="{ 'nav-text--active': homeActive || controlPanelActive }"
            @click="isAuthenticated ? navigateToControlPanel() : navigateToHome()"
          >
            {{ isAuthenticated ? 'Control Panel' : 'Home' }}
          </div>
          <div class="nav-item-partition">
            <font-awesome-icon icon="fa-solid fa-circle" />
          </div>
        </div>
      </transition>

      <transition name="pop" mode="out-in">
        <div v-if="showIcons" key="icon" class="nav-item-icon">
          <AwesomeButton
            class="navigation-button"
            icon="fa-solid fa-heart-pulse"
            label="Get Help"
            :on-click="navigateToGetHelp"
            :active="supportActive"
            :scale-factor="1.2"
            fill-space
            square
          />
        </div>
        <div v-else key="text" class="nav-item-text">
          <div
            role="button"
            class="nav-text nav-text--item"
            :class="{ 'nav-text--active': supportActive }"
            @click="navigateToGetHelp"
          >
            Get Help
          </div>
          <div class="nav-item-partition">
            <font-awesome-icon icon="fa-solid fa-circle" />
          </div>
        </div>
      </transition>

      <transition name="pop" mode="out-in">
        <div v-if="showIcons" key="icon" class="nav-item-icon">
          <AwesomeButton
            class="navigation-button"
            icon="fa-solid fa-user-astronaut"
            label="User"
            :on-click="navigateToUser"
            :active="userActive"
            :scale-factor="1.2"
            fill-space
            square
          />
        </div>
        <div v-else key="text" class="nav-item-text">
          <div
            role="button"
            class="nav-text nav-text--item"
            :class="{ 'nav-text--active': userActive }"
            @click="navigateToUser"
          >
            User
          </div>
        </div>
      </transition>
    </div>
  </nav>
</template>

<script setup lang="ts">
import SmartPicture from '@/shared/ui/images/SmartPicture.vue'
import Starfield from '@/shared/ui/cosmos/Starfield.vue'
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { storeToRefs } from 'pinia'
import { routeNames } from '@/router/route-names.ts'
import { useRouter } from 'vue-router'
import { computed, onMounted, onUnmounted, ref } from 'vue'

const ICONS_SWITCH_BREAKPOINT = 800

const authStore = useAuthStore()
const router = useRouter()

const { isAuthenticated } = storeToRefs(authStore)

const showIcons = ref(window.innerWidth <= ICONS_SWITCH_BREAKPOINT)

const iconSize = computed(() => (showIcons.value ? 40 : 60))

const controlPanelActive = computed(
  () => router.currentRoute.value.name === routeNames.controlPanel,
)
const homeActive = computed(() => router.currentRoute.value.name === routeNames.home)
const supportActive = computed(() => router.currentRoute.value.name === routeNames.getHelp)
const userActive = computed(() => router.currentRoute.value.name === routeNames.user)

async function navigateToControlPanel() {
  if (!isAuthenticated.value) return
  await router.push({ name: routeNames.controlPanel })
}

async function navigateToHome() {
  await router.push({ name: routeNames.home })
}

async function navigateToGetHelp() {
  await router.push({ name: routeNames.getHelp })
}

async function navigateToUser() {
  await router.push({ name: routeNames.user })
}

function updateShowIcons() {
  showIcons.value = window.innerWidth <= ICONS_SWITCH_BREAKPOINT
}

onMounted(() => {
  window.addEventListener('resize', updateShowIcons)
})

onUnmounted(() => {
  window.removeEventListener('resize', updateShowIcons)
})
</script>

<style scoped>
.navbar--theme {
  --nav--bg: transparent;
  --nav--text--color: #faf9f6;
  --nav--text--color--hover: #dad0f8;
  --starfield--star--color: #dad0f8;
}

.navbar {
  position: relative;
  flex: 0 0 var(--navbar-height);
  height: var(--navbar-height);
  display: flex;
  justify-content: space-between;
  background: var(--nav--bg);
  padding: 10px;
}

.nav-items {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  text-align: center;
  gap: 4px;
}

.nav-item-text {
  width: fit-content;
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.nav-item-icon {
  width: 40px;
  height: 40px;
}

.nav-item-partition {
  font-size: 0.4rem;
  color: var(--nav--text--color);
}

.nav-text {
  font-family: var(--navbar--font-family);
  font-weight: 600;
  letter-spacing: 0.1rem;
  word-spacing: 0.1rem;
  text-transform: uppercase;
  color: var(--nav--text--color);
  cursor: pointer;
  transition: color 0.3s ease-in-out;
}

@media (hover: hover) {
  .nav-text:hover {
    color: var(--nav--text--color--hover);
  }
}

.nav-text--active {
  color: var(--nav--text--color--hover);
}

.nav-text--title {
  font-size: 1.5rem;
  text-wrap: wrap;
}

.nav-text--item {
  font-size: 0.85rem;
  text-align: center;
  padding: 4px;
  border-radius: 9999px;
  transition: background 0.3s ease-in-out;
}

@media (hover: hover) {
  .nav-text--item:hover {
    background: rgba(250, 249, 246, 0.15);
  }
}

.nav-logo-container {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  gap: 10px;
}

.nav-logo {
  display: flex;
  flex-shrink: 0;
}

.pop-enter-active,
.pop-leave-active {
  transition:
    opacity 150ms ease,
    transform 150ms ease;
}

.pop-enter-from {
  opacity: 0;
  transform: scale(0.6);
}

.pop-leave-to {
  opacity: 0;
  transform: scale(0.6);
}

.pop-enter-to,
.pop-leave-from {
  opacity: 1;
  transform: scale(1);
}

@media (max-width: 800px) {
  .navbar {
    padding: 6px;
  }

  .nav-text--title {
    font-size: 1rem;
  }
}

@media (max-width: 460px) {
  .nav-text--title {
    max-width: 20ch;
    font-size: 0.9rem;
  }
}

@media (max-width: 320px) {
  .nav-text--title {
    display: none;
  }
}
</style>
