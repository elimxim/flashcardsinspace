import { defineStore } from 'pinia'

export interface FlashcardToggleState {
  flashcardSetSettingsOpen: boolean
  flashcardSetCreationOpen: boolean
  flashcardSetCreationInPlace: boolean
  flashcardCreationOpen: boolean
  flashcardEditOpen: boolean
  fileUploadOpen: boolean
}

export const useFlashcardToggleStore = defineStore('flashcard-toggle', {
  state: (): FlashcardToggleState => {
    return {
      flashcardSetSettingsOpen: false,
      flashcardSetCreationOpen: false,
      flashcardSetCreationInPlace: false,
      flashcardCreationOpen: false,
      flashcardEditOpen: false,
      fileUploadOpen: false,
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
    toggleFileUpload() {
      this.fileUploadOpen = !this.fileUploadOpen
    },
  },
})
