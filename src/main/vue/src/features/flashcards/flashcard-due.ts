import type { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import type { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import {
  getStage,
  learningStages,
  specialStages,
  Stage,
} from '@/features/flashcards/flashcard-stages.ts'
import { chronodayStatusesToStartReview } from '@/features/flashcards/chrono/chrono-logic.ts'
import { toUtcDay } from '@/shared/dates.ts'

/**
 * Days a flashcard rests in its stage before a Lightspeed day reviews it: about ¾ of the time
 * each stage is meant to take (4, 8, 16, 32, 64 days). A flashcard that reaches a stage shortly
 * before that stage's day waits for the next one instead of coming back almost immediately.
 */
const minDaysInStage = new Map<string, number>([
  [learningStages.S3.name, 3],
  [learningStages.S4.name, 6],
  [learningStages.S5.name, 12],
  [learningStages.S6.name, 24],
  [learningStages.S7.name, 48],
])

export function isFlashcardDue(flashcard: Flashcard, day: Chronoday): boolean {
  if (!chronodayStatusesToStartReview.has(day.status)) return false
  if (!day.stages.includes(flashcard.stage) || isReviewedFlashcard(flashcard, day)) return false
  return hasRestedEnough(flashcard, day)
}

function hasRestedEnough(flashcard: Flashcard, day: Chronoday): boolean {
  const minDays = minDaysInStage.get(flashcard.stage)
  if (minDays === undefined || !flashcard.lastReviewDate) return true
  return toUtcDay(day.chronodate) - toUtcDay(flashcard.lastReviewDate) >= minDays
}

function isReviewedFlashcard(flashcard: Flashcard, day: Chronoday): boolean {
  return flashcard.lastReviewDate === day.chronodate
}

export function isAttemptedFlashcard(flashcard: Flashcard, day: Chronoday) {
  return flashcard.stage === learningStages.S1.name && isReviewedFlashcard(flashcard, day)
}

export function flashcardStageOn(flashcard: Flashcard, day: Chronoday): Stage {
  if (isAttemptedFlashcard(flashcard, day)) return specialStages.ATTEMPTED
  return getStage(flashcard.stage)
}

export function countFlashcards(flashcards: Flashcard[], stage: Stage, currDay: Chronoday): number {
  return flashcards.filter((f) => flashcardStageOn(f, currDay) === stage).length
}
