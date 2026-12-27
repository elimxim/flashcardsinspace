import { ref, watch } from 'vue'
import {
  loadSelectedSetIdFromCookies,
  removeSelectedSetIdCookie,
  saveSelectedSetIdToCookies,
} from '@/features/flashcards/cookies.ts'

const selectedSetIdCookie = ref(loadSelectedSetIdFromCookies())

watch(selectedSetIdCookie, (newVal) => {
  if (newVal) {
    saveSelectedSetIdToCookies(newVal)
  } else {
    removeSelectedSetIdCookie()
  }
})

export { selectedSetIdCookie }
