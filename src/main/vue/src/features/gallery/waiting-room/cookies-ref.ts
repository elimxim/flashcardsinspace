import { zoomCookieRef } from '@/features/gallery/zoom-cookie.ts'
import {
  loadWaitingRoomSidebarExpandedFromCookies,
  loadWaitingRoomSortSettingsFromCookies,
  loadWaitingRoomZoomFromCookies,
  saveWaitingRoomSortSettingsToCookies,
  saveWaitingRoomZoomToCookies,
  setWaitingRoomSidebarExpandedToCookies,
} from '@/features/gallery/waiting-room/cookies.ts'
import { ref, watch } from 'vue'

const waitingRoomSidebarExpandedCookie = ref(loadWaitingRoomSidebarExpandedFromCookies())
const waitingRoomZoomCookie = zoomCookieRef(
  loadWaitingRoomZoomFromCookies,
  saveWaitingRoomZoomToCookies,
)
const waitingRoomSortSettingsCookie = ref(loadWaitingRoomSortSettingsFromCookies())

watch(waitingRoomSidebarExpandedCookie, (newVal) => {
  setWaitingRoomSidebarExpandedToCookies(newVal)
})

watch(waitingRoomSortSettingsCookie, (newVal) => {
  if (newVal) saveWaitingRoomSortSettingsToCookies(newVal)
})

export { waitingRoomSortSettingsCookie, waitingRoomZoomCookie, waitingRoomSidebarExpandedCookie }
