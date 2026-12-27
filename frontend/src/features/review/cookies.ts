import { loadCookie, removeCookie, saveCookie } from '@/shared/cookies.ts'

const COOKIE_REVERSED_REVIEWS = 'reversedReviews'

function reversedReviewsCookieName(setId: number): string {
  return `${COOKIE_REVERSED_REVIEWS}.${setId}`
}

function saveReversedReviewsToCookies(setId: number, value: string[]) {
  if (value.length > 0) {
    saveCookie(reversedReviewsCookieName(setId), value.join(','), 365)
  } else {
    removeCookie(reversedReviewsCookieName(setId))
  }
}

function loadReversedReviewsFromCookies(setId: number): string[] {
  const value = loadCookie(reversedReviewsCookieName(setId))
  return value ? value.split(',') : []
}

function removeReversedReviewsCookie(setId: number) {
  removeCookie(reversedReviewsCookieName(setId))
}

export { removeReversedReviewsCookie, loadReversedReviewsFromCookies, saveReversedReviewsToCookies }
