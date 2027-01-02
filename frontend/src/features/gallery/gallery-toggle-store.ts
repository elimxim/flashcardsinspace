import { defineStore } from 'pinia'

export interface GalleryToggleState {
  selectedReviewOpen: boolean
  flashcardsLaunchOpen: boolean
  flashcardsLandingOpen: boolean
  launchScheduleOpen: boolean
  liftoffOpen: boolean
}

export const useGalleryToggleStore = defineStore('gallery-toggle', {
  state: (): GalleryToggleState => {
    return {
      selectedReviewOpen: false,
      flashcardsLaunchOpen: false,
      flashcardsLandingOpen: false,
      launchScheduleOpen: false,
      liftoffOpen: false,
    }
  },
  actions: {
    toggleSelectedReview() {
      this.selectedReviewOpen = !this.selectedReviewOpen
    },
    toggleFlashcardsLaunch() {
      this.flashcardsLaunchOpen = !this.flashcardsLaunchOpen
    },
    toggleFlashcardsLanding() {
      this.flashcardsLandingOpen = !this.flashcardsLandingOpen
    },
    toggleLaunchSchedule() {
      this.launchScheduleOpen = !this.launchScheduleOpen
    },
  },
})
