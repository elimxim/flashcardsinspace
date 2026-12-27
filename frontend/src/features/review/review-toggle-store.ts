import { defineStore } from 'pinia'

export interface ReviewToggleState {
  quizOpen: boolean
}

export const useReviewToggleStore = defineStore('review-toggle', {
  state: (): ReviewToggleState => {
    return {
      quizOpen: false,
    }
  },
  actions: {
    toggleQuiz() {
      this.quizOpen = !this.quizOpen
    },
  },
})
