import { ref, watch } from 'vue'
import {
  loadGallerySidebarExpandedFromCookies,
  loadGallerySortSettingsFromCookies,
  loadGalleryZoomFromCookies,
  loadSelectedSetIdFromCookies,
  loadSidebarExpandedFromCookies,
  loadWaitingRoomSidebarExpandedFromCookies,
  loadWaitingRoomSortSettingsFromCookies,
  loadWaitingRoomZoomFromCookies,
  removeSelectedSetIdCookie,
  saveGallerySortSettingsToCookies,
  saveGalleryZoomToCookies,
  saveSelectedSetIdToCookies,
  setGallerySidebarExpandedToCookies,
  setSidebarExpandedToCookies,
  saveWaitingRoomSortSettingsToCookies,
  saveWaitingRoomZoomToCookies,
  setWaitingRoomSidebarExpandedToCookies,
} from '@/utils/cookies.ts'

function zoomCookieRef(load: () => number | undefined, save: (value: number) => void) {
  const zoom = ref(load())
  let saveTimeout: ReturnType<typeof setTimeout> | undefined
  watch(zoom, (newVal) => {
    clearTimeout(saveTimeout)
    if (newVal !== undefined) {
      saveTimeout = setTimeout(() => save(newVal), 1000)
    }
  })
  return zoom
}

const controlPanelSidebarExpandedCookie = ref(loadSidebarExpandedFromCookies())
const gallerySidebarExpandedCookie = ref(loadGallerySidebarExpandedFromCookies())
const galleryZoomCookie = zoomCookieRef(loadGalleryZoomFromCookies, saveGalleryZoomToCookies)
const gallerySortSettingsCookie = ref(loadGallerySortSettingsFromCookies())
const waitingRoomSidebarExpandedCookie = ref(loadWaitingRoomSidebarExpandedFromCookies())
const waitingRoomZoomCookie = zoomCookieRef(
  loadWaitingRoomZoomFromCookies,
  saveWaitingRoomZoomToCookies,
)
const waitingRoomSortSettingsCookie = ref(loadWaitingRoomSortSettingsFromCookies())
const selectedSetIdCookie = ref(loadSelectedSetIdFromCookies())

watch(controlPanelSidebarExpandedCookie, (newVal) => {
  setSidebarExpandedToCookies(newVal)
})

watch(gallerySidebarExpandedCookie, (newVal) => {
  setGallerySidebarExpandedToCookies(newVal)
})

watch(gallerySortSettingsCookie, (newVal) => {
  if (newVal) saveGallerySortSettingsToCookies(newVal)
})

watch(waitingRoomSidebarExpandedCookie, (newVal) => {
  setWaitingRoomSidebarExpandedToCookies(newVal)
})

watch(waitingRoomSortSettingsCookie, (newVal) => {
  if (newVal) saveWaitingRoomSortSettingsToCookies(newVal)
})

watch(selectedSetIdCookie, (newVal) => {
  if (newVal) {
    saveSelectedSetIdToCookies(newVal)
  } else {
    removeSelectedSetIdCookie()
  }
})

export {
  controlPanelSidebarExpandedCookie,
  gallerySidebarExpandedCookie,
  galleryZoomCookie,
  gallerySortSettingsCookie,
  waitingRoomSidebarExpandedCookie,
  waitingRoomZoomCookie,
  waitingRoomSortSettingsCookie,
  selectedSetIdCookie,
}
