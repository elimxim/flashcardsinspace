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
