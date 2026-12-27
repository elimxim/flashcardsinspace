import { reactive, toRefs } from 'vue'

const deviceTypeFeatures = () => {
  const features = { isMobile: false, isTablet: false, isDesktop: false }

  if (typeof window === 'undefined') return features

  const userAgent = navigator.userAgent.toLowerCase()
  const maxPoints = navigator.maxTouchPoints || 0
  const tableUserAgentRegex = /(tablet|ipad|playbook|silk)|(android(?!.*mobi))/i
  const mobileUserAgentRegex = /mobile|iphone|ipod|android|blackberry|iemobile/i

  features.isTablet =
    tableUserAgentRegex.test(userAgent) || (userAgent.includes('macintosh') && maxPoints > 1) // modern iPads
  features.isMobile = mobileUserAgentRegex.test(userAgent) && !features.isTablet
  features.isDesktop = !features.isMobile && !features.isTablet

  return features
}

const hardwareCapabilityFeatures = () => {
  const features = { hasTouch: false }

  if (typeof window === 'undefined') return features

  features.hasTouch = (navigator.maxTouchPoints || 0) > 0

  return features
}

const mediaQueries = {
  touchOnly: '(hover: none)',
  hover: '(hover: hover)',
  anyHover: '(any-hover: hover)',
  narrowScreen: '(max-width: 639px)',
}

type MediaFeature = keyof typeof mediaQueries

// Refs, so they stay reactive when destructured
const deviceMediaFeatures = () => {
  const features = reactive({
    // Primary input is a finger and no hover capability
    touchOnly: false,
    // Device supports hover (mouse/trackpad)
    hover: false,
    // Any secondary input supports hover (e.g., mouse plugged into tablet)
    anyHover: false,
    narrowScreen: false,
  })

  if (typeof window === 'undefined') return toRefs(features)

  for (const feature of Object.keys(mediaQueries) as MediaFeature[]) {
    const query = window.matchMedia(mediaQueries[feature])
    features[feature] = query.matches
    query.addEventListener('change', (event) => {
      features[feature] = event.matches
    })
  }

  return toRefs(features)
}

const { touchOnly, hover, anyHover, narrowScreen } = deviceMediaFeatures()
const { isMobile, isTablet, isDesktop } = deviceTypeFeatures()
const { hasTouch } = hardwareCapabilityFeatures()

export const UXConfig = {
  // Whether the user can see the animation of a tap
  get showAnimationOnTap() {
    return !hover.value
  },
  // Whether the user can see the tooltip
  get showTooltips() {
    return hover.value
  },
  // Whether the user can see the navigation buttons
  get showNavButtons() {
    return isDesktop || isTablet || hover.value
  },
  // Whether the user can swipe
  get canSwipe() {
    return hasTouch
  },
  // Whether the user can see the swipe hints
  get showSwipeHints() {
    return hasTouch
  },
  // Whether the user should see the learning stages widget expanded
  get expandLearningStagesWidget() {
    return touchOnly.value
  },
  // Assume mobile/tablet browsers will block autoplay until a user gesture
  get hasStrictAudio() {
    return isMobile || isTablet
  },
  // Whether the user can zoom with a slider rather than only by pinching
  get showZoomSlider() {
    return isDesktop
  },
  // Whether the user can see sheet modals
  get showSheetModals() {
    return touchOnly.value && narrowScreen.value
  },
  // Whether Stacy the Space Cow reacts on user's cursor
  get interactiveStacy() {
    return anyHover.value
  },
  // Whether times are picked by rolling rather than from grids
  get showTimeRollers() {
    return touchOnly.value
  },
  // Whether the calendar alarm should react on hover
  get toggleCalendarAlarmPopupOnHover() {
    return hover.value
  },
}
