import { describe, expect, it } from 'vitest'
import {
  changedSides,
  findExactDuplicateFlashcard,
  findDuplicates,
} from '@/features/flashcards/flashcard-logic.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'

describe('findDuplicates', () => {
  it('should return empty set when no duplicates', () => {
    const candidates = [
      { frontSide: 'A', backSide: 'B' },
      { frontSide: 'C', backSide: 'D' },
    ]
    const existing = [makeFlashcard(1, 'X', 'Y')]

    const result = findDuplicates(candidates, existing)

    expect(result.size).toBe(0)
  })

  it('should detect duplicate matching existing flashcard', () => {
    const candidates = [
      { frontSide: 'Hello', backSide: 'World' },
      { frontSide: 'Foo', backSide: 'Bar' },
    ]
    const existing = [makeFlashcard(1, 'Hello', 'World')]

    const result = findDuplicates(candidates, existing)

    expect(result).toContain(0)
    expect(result).not.toContain(1)
  })

  it('should detect duplicate case-insensitively', () => {
    const candidates = [{ frontSide: 'hello', backSide: 'world' }]
    const existing = [makeFlashcard(1, 'HELLO', 'WORLD')]

    const result = findDuplicates(candidates, existing)

    expect(result).toContain(0)
  })

  it('should detect intra-batch duplicates', () => {
    const candidates = [
      { frontSide: 'A', backSide: 'B' },
      { frontSide: 'A', backSide: 'B' },
    ]
    const existing: Flashcard[] = []

    const result = findDuplicates(candidates, existing)

    expect(result).not.toContain(0)
    expect(result).toContain(1)
  })

  it('should NOT flag partial match as duplicate', () => {
    const candidates = [{ frontSide: 'Hello', backSide: 'Earth' }]
    const existing = [makeFlashcard(1, 'Hello', 'World')]

    const result = findDuplicates(candidates, existing)

    expect(result.size).toBe(0)
  })

  it('should detect duplicate with leading/trailing whitespace in existing', () => {
    const candidates = [{ frontSide: 'Hello', backSide: 'World' }]
    const existing = [makeFlashcard(1, '  Hello  ', '  World  ')]

    const result = findDuplicates(candidates, existing)

    expect(result).toContain(0)
  })
})

describe('findExactDuplicateFlashcard', () => {
  it('should return the flashcard with matching sides', () => {
    const existing = [makeFlashcard(1, 'Hello', 'World'), makeFlashcard(2, 'Foo', 'Bar')]

    const result = findExactDuplicateFlashcard({ frontSide: 'Foo', backSide: 'Bar' }, existing)

    expect(result?.id).toBe(2)
  })

  it('should ignore case and surrounding or repeated whitespace', () => {
    const existing = [makeFlashcard(1, 'Good  morning', 'Bonjour')]

    const result = findExactDuplicateFlashcard(
      { frontSide: '  good morning ', backSide: 'BONJOUR\n' },
      existing,
    )

    expect(result?.id).toBe(1)
  })

  it('should NOT match when only one side is the same', () => {
    const existing = [makeFlashcard(1, 'Hello', 'World')]

    const result = findExactDuplicateFlashcard({ frontSide: 'Hello', backSide: 'Earth' }, existing)

    expect(result).toBeUndefined()
  })

  it('should NOT match when a side has no text', () => {
    const existing = [makeFlashcard(1, 'Hello', ''), makeFlashcard(2, '', '')]

    expect(findExactDuplicateFlashcard({ frontSide: 'Hello', backSide: '' }, existing)).toBeUndefined()
    expect(
      findExactDuplicateFlashcard({ frontSide: '  ', backSide: null }, existing),
    ).toBeUndefined()
  })
})

describe('changedSides', () => {
  const flashcard = makeFlashcard(1, 'Hello', 'World')

  it('should name only the edited side', () => {
    expect(changedSides(flashcard, 'Hi', 'World')).toEqual({ frontSide: 'Hi' })
    expect(changedSides(flashcard, 'Hello', 'Mars')).toEqual({ backSide: 'Mars' })
    expect(changedSides(flashcard, 'Hi', 'Mars')).toEqual({ frontSide: 'Hi', backSide: 'Mars' })
  })

  it('should name nothing when both sides are as before', () => {
    expect(changedSides(flashcard, 'Hello', 'World')).toEqual({})
  })

  it('should send an empty text for a cleared side, as a missing one is kept', () => {
    expect(changedSides(flashcard, '', 'World')).toEqual({ frontSide: '' })
  })

  it('should NOT count an empty input over a side without text as a change', () => {
    expect(changedSides(makeFlashcard(1, null, 'World'), '', 'World')).toEqual({})
    expect(changedSides(makeFlashcard(1, null, 'World'), 'Hello', 'World')).toEqual({ frontSide: 'Hello' })
  })
})

function makeFlashcard(id: number, frontSide: string | null, backSide: string | null): Flashcard {
  return {
    id,
    frontSide,
    backSide,
    stage: 'S1',
    timesReviewed: 0,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: '2026-04-13',
    lastReviewDate: null,
    lastUpdatedAt: null,
  }
}
