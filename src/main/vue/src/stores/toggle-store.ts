import { defineStore } from 'pinia'

export interface ToggleState {
  flashcardSetSettingsOpen: boolean
  flashcardSetCreationOpen: boolean
  flashcardCreationOpen: boolean
  flashcardEditOpen: boolean
  calendarOpen: boolean
  quizOpen: boolean
  selectedReviewOpen: boolean
  fileUploadOpen: boolean
  moveToS1Open: boolean
  openZoomOverlays: symbol[]
}

export const useToggleStore = defineStore('toggle', {
  state: (): ToggleState => {
    return {
      flashcardSetSettingsOpen: false,
      flashcardSetCreationOpen: false,
      flashcardCreationOpen: false,
      flashcardEditOpen: false,
      calendarOpen: false,
      quizOpen: false,
      selectedReviewOpen: false,
      fileUploadOpen: false,
      moveToS1Open: false,
      openZoomOverlays: [],
    }
  },
  actions: {
    toggleFlashcardSetSettings() {
      this.flashcardSetSettingsOpen = !this.flashcardSetSettingsOpen
    },
    toggleFlashcardSetCreation() {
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
        this.moveToS1Open
      )
    },
  },
})
