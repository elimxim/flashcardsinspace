import { describe, expect, it } from 'vitest'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import type { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'
import {
  learningStages,
  specialStages,
  type Stage,
} from '@/features/flashcards/flashcard-stages.ts'
import {
  countFlashcards,
  flashcardStageOn,
  isFlashcardDue,
} from '@/features/flashcards/flashcard-due.ts'

describe('isFlashcardDue', () => {
  const day = (stages: string[], status = chronodayStatuses.NOT_STARTED): Chronoday => ({
    id: 1,
    chronodate: '2026-03-20',
    seqNumber: 40,
    status: status,
    stages: stages,
  })

  it('should not count anything on a day off', () => {
    const card = flashcard(21, learningStages.S2)

    expect(isFlashcardDue(card, day(['S2', 'S1'], chronodayStatuses.OFF))).toBe(false)
  })

  it('should count a flashcard without a review date', () => {
    const card = flashcard(32, learningStages.S3)

    expect(isFlashcardDue(card, day(['S3']))).toBe(true)
  })

  it('should not count a flashcard whose stage the day skips', () => {
    const card = flashcard(31, learningStages.S3)

    expect(isFlashcardDue(card, day(['S2', 'S1']))).toBe(false)
  })

  it('should not count waiting room and attempted flashcards', () => {
    const waiting = flashcard(11, specialStages.WAITING_ROOM)
    const attempted = {
      ...reviewedOn(12, learningStages.S1, '2026-03-20'),
      creationDate: '2026-03-01',
    }

    expect(isFlashcardDue(waiting, day(['S1']))).toBe(false)
    expect(isFlashcardDue(attempted, day(['S1']))).toBe(false)
  })

  it('should count an S1 flashcard created today', () => {
    const card = { ...flashcard(13, learningStages.S1), creationDate: '2026-03-20' }

    expect(isFlashcardDue(card, day(['S1']))).toBe(true)
  })

  it('should count a flashcard once it has rested in its stage', () => {
    const early = reviewedOn(31, learningStages.S3, '2026-03-18')
    const ready = reviewedOn(32, learningStages.S3, '2026-03-17')

    expect(isFlashcardDue(early, day(['S3', 'S1']))).toBe(false)
    expect(isFlashcardDue(ready, day(['S3', 'S1']))).toBe(true)
  })
})

describe('flashcardStageOn', () => {
  const today: Chronoday = {
    id: 1,
    chronodate: '2026-03-20',
    seqNumber: 40,
    status: chronodayStatuses.NOT_STARTED,
    stages: [],
  }

  it('should keep a waiting room flashcard there whenever it was created', () => {
    const old = { ...flashcard(1, specialStages.WAITING_ROOM), creationDate: '2026-03-01' }
    const fresh = { ...flashcard(6, specialStages.WAITING_ROOM), creationDate: '2026-03-20' }

    expect(flashcardStageOn(old, today)).toBe(specialStages.WAITING_ROOM)
    expect(flashcardStageOn(fresh, today)).toBe(specialStages.WAITING_ROOM)
  })

  it('should keep an S1 flashcard created today in S1', () => {
    const card = { ...flashcard(7, learningStages.S1), creationDate: '2026-03-20' }

    expect(flashcardStageOn(card, today)).toBe(learningStages.S1)
  })

  it('should treat an S1 flashcard reviewed today as attempted', () => {
    const card = { ...reviewedOn(2, learningStages.S1, '2026-03-20'), creationDate: '2026-03-01' }

    expect(flashcardStageOn(card, today)).toBe(specialStages.ATTEMPTED)
  })

  it('should keep any other flashcard in its own stage', () => {
    const s1 = { ...reviewedOn(3, learningStages.S1, '2026-03-19'), creationDate: '2026-03-01' }
    const s4 = { ...flashcard(4, learningStages.S4), creationDate: '2026-03-20' }
    const outer = { ...flashcard(5, specialStages.OUTER_SPACE), creationDate: '2026-03-01' }

    expect(flashcardStageOn(s1, today)).toBe(learningStages.S1)
    expect(flashcardStageOn(s4, today)).toBe(learningStages.S4)
    expect(flashcardStageOn(outer, today)).toBe(specialStages.OUTER_SPACE)
  })
})

describe('countFlashcards', () => {
  const today: Chronoday = {
    id: 1,
    chronodate: '2026-03-20',
    seqNumber: 40,
    status: chronodayStatuses.NOT_STARTED,
    stages: [],
  }
  const waiting = flashcard(1, specialStages.WAITING_ROOM)
  const attempted = {
    ...reviewedOn(2, learningStages.S1, '2026-03-20'),
    creationDate: '2026-03-01',
  }
  const s1 = { ...reviewedOn(3, learningStages.S1, '2026-03-19'), creationDate: '2026-03-01' }
  const outer = flashcard(4, specialStages.OUTER_SPACE)
  const cards = [waiting, attempted, s1, outer]

  it('should count each flashcard in its stage on the day', () => {
    expect(countFlashcards(cards, specialStages.WAITING_ROOM, today)).toBe(1)
    expect(countFlashcards(cards, specialStages.ATTEMPTED, today)).toBe(1)
    expect(countFlashcards(cards, learningStages.S1, today)).toBe(1)
    expect(countFlashcards(cards, specialStages.OUTER_SPACE, today)).toBe(1)
  })
})

function reviewedOn(id: number, stage: Stage, lastReviewDate: string): Flashcard {
  return { ...flashcard(id, stage), lastReviewDate: lastReviewDate }
}

function flashcard(id: number, stage: Stage): Flashcard {
  return {
    id: id,
    frontSide: null,
    backSide: null,
    stage: stage.name,
    timesReviewed: 0,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: new Date().toString(),
    lastReviewDate: null,
    lastUpdatedAt: null,
  }
}
