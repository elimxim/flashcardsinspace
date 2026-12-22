import { defineStore } from 'pinia'

export interface ToggleState {
  flashcardSetSettingsOpen: boolean
  flashcardSetCreationOpen: boolean
  flashcardSetCreationInPlace: boolean
  flashcardCreationOpen: boolean
  flashcardEditOpen: boolean
  calendarOpen: boolean
  quizOpen: boolean
  selectedReviewOpen: boolean
  fileUploadOpen: boolean
  moveToS1Open: boolean
  launchScheduleOpen: boolean
  flashcardsLaunchedOpen: boolean
  openZoomOverlays: symbol[]
  newFlashcardSetHovered: boolean
}

export const useToggleStore = defineStore('toggle', {
  state: (): ToggleState => {
    return {
      flashcardSetSettingsOpen: false,
      flashcardSetCreationOpen: false,
      flashcardSetCreationInPlace: false,
      flashcardCreationOpen: false,
      flashcardEditOpen: false,
      calendarOpen: false,
      quizOpen: false,
      selectedReviewOpen: false,
      fileUploadOpen: false,
      moveToS1Open: false,
      launchScheduleOpen: false,
      flashcardsLaunchedOpen: false,
      openZoomOverlays: [],
      newFlashcardSetHovered: false,
    }
  },
  actions: {
    toggleFlashcardSetSettings() {
      this.flashcardSetSettingsOpen = !this.flashcardSetSettingsOpen
    },
    toggleFlashcardSetCreation() {
      if (!this.flashcardSetCreationOpen) this.flashcardSetCreationInPlace = false
      this.flashcardSetCreationOpen = !this.flashcardSetCreationOpen
    },
    toggleFlashcardSetCreationInPlace() {
      if (!this.flashcardSetCreationOpen) this.flashcardSetCreationInPlace = true
      this.flashcardSetCreationOpen = !this.flashcardSetCreationOpen
    },
    toggleFlashcardCreation() {
      this.flashcardCreationOpen = !this.flashcardCreationOpen
    },
    toggleFlashcardEdit() {
      this.flashcardEditOpen = !this.flashcardEditOpen
    },
    toggleCalendar() {
      this.calendarOpen = !this.calendarOpen
    },
    toggleQuiz() {
      this.quizOpen = !this.quizOpen
    },
    toggleSelectedReview() {
      this.selectedReviewOpen = !this.selectedReviewOpen
    },
    toggleFileUpload() {
      this.fileUploadOpen = !this.fileUploadOpen
    },
    toggleMoveToS1() {
      this.moveToS1Open = !this.moveToS1Open
    },
    toggleLaunchSchedule() {
      this.launchScheduleOpen = !this.launchScheduleOpen
    },
    toggleFlashcardsLaunched() {
      this.flashcardsLaunchedOpen = !this.flashcardsLaunchedOpen
    },
    openZoomOverlay(overlay: symbol) {
      this.openZoomOverlays.push(overlay)
    },
    closeZoomOverlay(overlay: symbol) {
      this.openZoomOverlays = this.openZoomOverlays.filter((it) => it !== overlay)
    },
    isInnermostZoomOverlay(overlay: symbol): boolean {
      return this.openZoomOverlays[this.openZoomOverlays.length - 1] === overlay
    },
    isAnyModalOpen(): boolean {
      return (
        this.openZoomOverlays.length > 0 ||
        this.flashcardSetSettingsOpen ||
        this.flashcardSetCreationOpen ||
        this.flashcardCreationOpen ||
        this.flashcardEditOpen ||
        this.calendarOpen ||
        this.quizOpen ||
        this.selectedReviewOpen ||
        this.fileUploadOpen ||
        this.moveToS1Open ||
        this.launchScheduleOpen ||
        this.flashcardsLaunchedOpen
      )
    },
  },
})
