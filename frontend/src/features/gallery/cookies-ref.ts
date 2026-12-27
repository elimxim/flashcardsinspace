import { ref, watch } from 'vue'
import {
  loadGallerySidebarExpandedFromCookies,
  loadGallerySortSettingsFromCookies,
  loadGalleryZoomFromCookies,
  saveGallerySortSettingsToCookies,
  saveGalleryZoomToCookies,
  setGallerySidebarExpandedToCookies,
} from '@/features/gallery/cookies.ts'
import { zoomCookieRef } from '@/features/gallery/zoom-cookie.ts'

const gallerySidebarExpandedCookie = ref(loadGallerySidebarExpandedFromCookies())
const galleryZoomCookie = zoomCookieRef(loadGalleryZoomFromCookies, saveGalleryZoomToCookies)
const gallerySortSettingsCookie = ref(loadGallerySortSettingsFromCookies())

watch(gallerySidebarExpandedCookie, (newVal) => {
  setGallerySidebarExpandedToCookies(newVal)
})

watch(gallerySortSettingsCookie, (newVal) => {
  if (newVal) saveGallerySortSettingsToCookies(newVal)
})

export { gallerySortSettingsCookie, galleryZoomCookie, gallerySidebarExpandedCookie }
