import { ref, watch } from 'vue'
import {
  loadControlPanelSidebarExpandedFromCookies,
  setControlPanelSidebarExpandedToCookies,
} from '@/features/control-panel/cookies.ts'

const controlPanelSidebarExpandedCookie = ref(loadControlPanelSidebarExpandedFromCookies())

watch(controlPanelSidebarExpandedCookie, (newVal) => {
  setControlPanelSidebarExpandedToCookies(newVal)
})

export { controlPanelSidebarExpandedCookie }
