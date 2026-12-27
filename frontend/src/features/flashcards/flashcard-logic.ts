import { type Flashcard, FlashcardContent } from '@/features/flashcards/flashcard-model.ts'
import { specialStages } from '@/features/flashcards/flashcard-stages.ts'
import type { Language } from '@/shared/language/language.ts'
import { FlashcardSet, FlashcardSetExtra } from '@/features/flashcards/flashcard-set-model.ts'

export const flashcardSetStatuses = {
  ACTIVE: 'ACTIVE',
  SUSPENDED: 'SUSPENDED',
  ARCHIVED: 'ARCHIVED',
}

export const flashcardSides = {
  FRONT: 'FRONT',
  BACK: 'BACK',
}

export function newFlashcard(
  frontSide: string | null,
  backSide: string | null,
  chronodate: string,
): Flashcard {
  return {
    id: 0,
    frontSide: frontSide,
    backSide: backSide,
    stage: specialStages.WAITING_ROOM.name,
    timesReviewed: 0,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: chronodate,
    lastReviewDate: null,
    lastUpdatedAt: null,
  }
}

export function changeFlashcardSides(
  flashcard: Flashcard,
  frontSide: string,
  backSide: string,
): boolean {
  let changed = false
  if ((flashcard.frontSide ?? '') !== frontSide) {
    flashcard.frontSide = frontSide
    changed = true
  }
  if ((flashcard.backSide ?? '') !== backSide) {
    flashcard.backSide = backSide
    changed = true
  }

  if (changed) {
    flashcard.lastUpdatedAt = new Date()
  }

  return changed
}

export function copyFlashcardSet(value: FlashcardSet): FlashcardSet {
  return JSON.parse(JSON.stringify(value))
}

export function copyFlashcard(value: Flashcard): Flashcard {
  return JSON.parse(JSON.stringify(value))
}

export function sortFlashcardSets(flashcardSets: FlashcardSet[]): FlashcardSet[] {
  return flashcardSets.sort((a, b) => {
    return a.name.localeCompare(b.name)
  })
}

export function createFlashcardSet(name: string, language: Language): FlashcardSet {
  return {
    id: 0,
    name: name,
    status: flashcardSetStatuses.ACTIVE,
    languageId: language.id,
    createdAt: new Date(),
    startedAt: null,
    lastUpdatedAt: null,
  }
}

export function mapFlashcardSetExtra(
  flashcardSetExtras: FlashcardSetExtra[],
): Map<number, FlashcardSetExtra> {
  return new Map(flashcardSetExtras.map((v) => [v.id, v]))
}

export function findDuplicates(candidates: FlashcardContent[], existing: Flashcard[]): Set<number> {
  const existingSet = new Set(existing.map(flashcardContentKey))
  const duplicates = new Set<number>()
  const seen = new Set<string>()
  for (let i = 0; i < candidates.length; i++) {
    const key = flashcardContentKey(candidates[i])
    if (existingSet.has(key) || seen.has(key)) {
      duplicates.add(i)
    } else {
      seen.add(key)
    }
  }
  return duplicates
}

/**
 * Finds a flashcard which both sides match the given content.
 * Sides without text (e.g. picture-only) are not be compared.
 */
export function findExactDuplicateFlashcard(
  content: FlashcardContent,
  existing: Flashcard[],
): Flashcard | undefined {
  if (!content.frontSide?.trim() || !content.backSide?.trim()) return undefined
  const key = flashcardContentKey(content)
  return existing.find((f) => flashcardContentKey(f) === key)
}

function flashcardContentKey(content: FlashcardContent): string {
  return `${normalizeSide(content.frontSide)}::${normalizeSide(content.backSide)}`
}

function normalizeSide(side: string | null): string {
  return side?.trim().replace(/\s+/g, ' ').toLowerCase() ?? ''
}
