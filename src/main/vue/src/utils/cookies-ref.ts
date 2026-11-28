import { ref, watch } from 'vue'
import {
  loadGallerySidebarExpandedFromCookies,
  loadGalleryZoomFromCookies,
  loadSelectedSetIdFromCookies,
  loadSidebarExpandedFromCookies,
  removeSelectedSetIdCookie,
  saveGalleryZoomToCookies,
  saveSelectedSetIdToCookies,
  setGallerySidebarExpandedToCookies,
  setSidebarExpandedToCookies,
} from '@/utils/cookies.ts'

const controlPanelSidebarExpandedCookie = ref(loadSidebarExpandedFromCookies())
const gallerySidebarExpandedCookie = ref(loadGallerySidebarExpandedFromCookies())
const galleryZoomCookie = ref(loadGalleryZoomFromCookies())
const selectedSetIdCookie = ref(loadSelectedSetIdFromCookies())

watch(controlPanelSidebarExpandedCookie, (newVal) => {
  setSidebarExpandedToCookies(newVal)
})

watch(gallerySidebarExpandedCookie, (newVal) => {
  setGallerySidebarExpandedToCookies(newVal)
})

let zoomSaveTimeout: ReturnType<typeof setTimeout> | undefined
watch(galleryZoomCookie, (newVal) => {
  clearTimeout(zoomSaveTimeout)
  if (newVal !== undefined) {
    zoomSaveTimeout = setTimeout(() => saveGalleryZoomToCookies(newVal), 1000)
  }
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
  selectedSetIdCookie,
}
