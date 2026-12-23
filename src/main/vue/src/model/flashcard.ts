export interface ReviewHistory {
  history: ReviewInfo[]
}

export interface ReviewInfo {
  stage: string
  reviewDate: string // "yyyy-MM-dd"
}

export interface FlashcardReview {
  flashcardId: number
  reviewDate: string // "yyyy-MM-dd"
  fromStage: string
  toStage: string
}

export interface Flashcard {
  id: number
  frontSide: string | null
  backSide: string | null
  stage: string
  timesReviewed: number
  timesAttempted: number
  reviewHistory: ReviewHistory
  creationDate: string // "yyyy-MM-dd"
  lastReviewDate: string | null // "yyyy-MM-dd"
  lastUpdatedAt: Date | null // ZonedDateTime
}

export interface FlashcardAudio {
  id: number
  side: string
  mimeType: string | null
  audioSize: number
  flashcardId: number
  uploadedAt: Date | null // ZonedDateTime
}

export interface FlashcardAudioMetadata {
  audioId: number
  flashcardSide: string
  flashcardId: number
}

export interface FlashcardPicture {
  id: number
  side: string
  mimeType: string | null
  pictureSize: number
  width: number
  height: number
  flashcardId: number
  uploadedAt: Date | null // ZonedDateTime
}

export interface FlashcardPictureMetadata {
  pictureId: number
  flashcardSide: string
  flashcardId: number
  width: number
  height: number
}

export interface FlashcardSet {
  id: number
  name: string
  status: string
  languageId: number
  createdAt: Date // ZonedDateTime
  startedAt: Date | null // ZonedDateTime
  lastUpdatedAt: Date | null // ZonedDateTime
}

export interface FlashcardSetExtra {
  id: number
  flashcardsNumber: number
}

export interface FlashcardContent {
  frontSide: string | null
  backSide: string | null
}
