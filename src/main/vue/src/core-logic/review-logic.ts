import { type Flashcard } from '@/model/flashcard.ts'
import {
  type Stage,
  getStage,
  specialStages,
  stageNameMap,
  stageOrderMap,
  learningStages,
  specialStageSet,
} from '@/core-logic/stage-logic.ts'
import type { Chronoday } from '@/model/chrono.ts'
import { chronodayStatusesToStartReview } from '@/core-logic/chrono-logic.ts'
import { shuffle, toUtcDay } from '@/utils/utils.ts'
import { Log, LogTag } from '@/utils/logger.ts'

export enum ReviewSessionType {
  LIGHTSPEED = 'LIGHTSPEED',
  UNKNOWN = 'UNKNOWN',
  ATTEMPTED = 'ATTEMPTED',
  OUTER_SPACE = 'OUTER_SPACE',
  QUIZ = 'QUIZ',
  SELECTED = 'SELECTED',
}

export class ReviewMode {
  constructor(
    public sessionType: ReviewSessionType,
    public topic: string,
  ) {}

  isLightspeed(): boolean {
    return this.sessionType === ReviewSessionType.LIGHTSPEED
  }
  isUnknown(): boolean {
    return this.sessionType === ReviewSessionType.UNKNOWN
  }
  isAttempted(): boolean {
    return this.sessionType === ReviewSessionType.ATTEMPTED
  }
  isOuterSpace(): boolean {
    return this.sessionType === ReviewSessionType.OUTER_SPACE
  }
  isQuiz(): boolean {
    return this.sessionType === ReviewSessionType.QUIZ
  }
  isSelected(): boolean {
    return this.sessionType === ReviewSessionType.SELECTED
  }
  isSpecial(): boolean {
    return this.isUnknown() || this.isAttempted() || this.isOuterSpace()
  }
}

export const reviewIcons = new Map<ReviewSessionType, string>([
  [ReviewSessionType.LIGHTSPEED, 'fa-solid fa-rocket'],
  [ReviewSessionType.QUIZ, 'fa-solid fa-q'],
  [ReviewSessionType.UNKNOWN, 'fa-regular fa-circle-question'],
  [ReviewSessionType.ATTEMPTED, 'fa-solid fa-rotate-right'],
  [ReviewSessionType.OUTER_SPACE, 'fa-solid fa-star'],
  [ReviewSessionType.SELECTED, 'fa-solid fa-filter'],
])

export function determineReviewMode(sessionType: string | undefined, stages: Stage[]): ReviewMode {
  if (sessionType) {
    const reviewMode = sessionToReviewMode(sessionType, stages)
    if (reviewMode) {
      return reviewMode
    }
  }

  return new ReviewMode(ReviewSessionType.LIGHTSPEED, '')
}

export function sessionToReviewMode(sessionType: string, stages: Stage[]): ReviewMode | undefined {
  switch (sessionType) {
    case ReviewSessionType.LIGHTSPEED:
      return new ReviewMode(ReviewSessionType.LIGHTSPEED, '')
    case ReviewSessionType.UNKNOWN:
      return new ReviewMode(ReviewSessionType.UNKNOWN, specialStages.UNKNOWN.displayName)
    case ReviewSessionType.ATTEMPTED:
      return new ReviewMode(ReviewSessionType.ATTEMPTED, specialStages.ATTEMPTED.displayName)
    case ReviewSessionType.OUTER_SPACE:
      return new ReviewMode(ReviewSessionType.OUTER_SPACE, '')
    case ReviewSessionType.QUIZ:
      if (stages.every((s) => specialStageSet.has(s))) {
        return new ReviewMode(ReviewSessionType.QUIZ, 'Quiz')
      }
      break
    case ReviewSessionType.SELECTED:
      return new ReviewMode(ReviewSessionType.SELECTED, 'Selected')
  }

  return undefined
}

export function specialStageToReviewSessionType(stage: Stage): ReviewSessionType | undefined {
  if (stage === specialStages.UNKNOWN) return ReviewSessionType.UNKNOWN
  if (stage === specialStages.ATTEMPTED) return ReviewSessionType.ATTEMPTED
  if (stage === specialStages.OUTER_SPACE) return ReviewSessionType.OUTER_SPACE
  return undefined
}

export function reviewSessionTypeToSpecialStage(sessionType: ReviewSessionType): Stage | undefined {
  if (sessionType === ReviewSessionType.UNKNOWN) return specialStages.UNKNOWN
  if (sessionType === ReviewSessionType.ATTEMPTED) return specialStages.ATTEMPTED
  if (sessionType === ReviewSessionType.OUTER_SPACE) return specialStages.OUTER_SPACE
  return undefined
}

export interface ReviewQueue {
  shuffle(): void

  prev(): Flashcard | undefined

  next(): Flashcard | undefined

  lookahead(count: number): Flashcard[]

  lookbehind(count: number): Flashcard[]

  remaining(stage?: Stage): number

  remainingFlashcards(): Flashcard[]

  removeCurrent(): void
}

export class EmptyReviewQueue implements ReviewQueue {
  public shuffle() {}

  public prev(): Flashcard | undefined {
    return undefined
  }

  public next(): Flashcard | undefined {
    return undefined
  }

  public lookahead(): Flashcard[] {
    return []
  }

  public lookbehind(): Flashcard[] {
    return []
  }

  public remaining(): number {
    return 0
  }

  public remainingFlashcards(): Flashcard[] {
    return []
  }

  public removeCurrent() {}
}

export class MultiStageReviewQueue implements ReviewQueue {
  private readonly flashcardMap: Map<Stage, Flashcard[]>
  private currStage: Stage

  public constructor(flashcards: Map<Stage, Flashcard[]>) {
    this.flashcardMap = new Map()
    flashcards.forEach((flashcards, stage) => {
      this.flashcardMap.set(stage, [...flashcards])
    })
    this.currStage = learningStages.S7
  }

  public shuffle() {
    this.flashcardMap.forEach((flashcards) => {
      shuffle(flashcards)
    })
  }

  public prev(): Flashcard | undefined {
    return undefined
  }

  public next(): Flashcard | undefined {
    const flashcards = this.flashcardMap.get(this.currStage)
    if (flashcards === undefined || flashcards.length === 0) {
      const nextStage = this.nextStage()
      if (nextStage) {
        this.currStage = nextStage
        return this.next()
      }
    } else {
      return flashcards.shift()
    }
  }

  public lookahead(count: number): Flashcard[] {
    const result: Flashcard[] = []
    if (count <= 0) return result

    for (let i = this.currStage.order; i >= learningStages.S1.order; i--) {
      const stage = stageOrderMap.get(i)
      if (stage === undefined) continue
      const flashcards = this.flashcardMap.get(stage)
      if (flashcards === undefined) continue
      for (const flashcard of flashcards) {
        result.push(flashcard)
        if (result.length === count) return result
      }
    }

    return result
  }

  public lookbehind(): Flashcard[] {
    return []
  }

  private nextStage(): Stage | undefined {
    for (let i = this.currStage.order - 1; i >= learningStages.S1.order; i--) {
      const stage = stageOrderMap.get(i)
      if (stage !== undefined && this.flashcardMap.has(stage)) {
        const flashcards = this.flashcardMap.get(stage)
        if (flashcards !== undefined && flashcards.length > 0) {
          return stage
        }
      }
    }
  }

  public remaining(stage?: Stage): number {
    if (stage) {
      return this.flashcardMap.get(stage)?.length ?? 0
    }

    let total = 0
    this.flashcardMap.forEach((flashcards) => {
      total += flashcards.length
    })
    return total
  }

  public remainingFlashcards(): Flashcard[] {
    return [...this.flashcardMap.values()].flat()
  }

  public removeCurrent() {}
}

export class MonoStageReviewQueue implements ReviewQueue {
  private readonly flashcards: Flashcard[]
  private index: number

  constructor(flashcards: Flashcard[]) {
    this.flashcards = [...flashcards]
    this.index = -1
  }

  public shuffle() {
    shuffle(this.flashcards)
  }

  public prev(): Flashcard | undefined {
    if (this.index < 0) return undefined
    if (this.index === 0) return this.flashcards[0]
    return this.flashcards[--this.index]
  }

  public next(): Flashcard | undefined {
    if (this.index >= this.flashcards.length) return undefined
    return this.flashcards[++this.index]
  }

  public lookahead(count: number): Flashcard[] {
    if (count <= 0) return []
    return this.flashcards.slice(this.index + 1, this.index + 1 + count)
  }

  public lookbehind(count: number): Flashcard[] {
    if (count <= 0 || this.index <= 0) return []
    return this.flashcards.slice(Math.max(0, this.index - count), this.index)
  }

  public remaining(): number {
    if (this.index >= this.flashcards.length) return 0
    return this.flashcards.length - (this.index + 1)
  }

  public remainingFlashcards(): Flashcard[] {
    return [...this.flashcards]
  }

  public removeCurrent() {
    if (this.index < 0) return
    this.flashcards.splice(this.index, 1)
    this.index--
  }
}

export function createReviewQueue(flashcards: Flashcard[], currDay: Chronoday): ReviewQueue {
  if (!chronodayStatusesToStartReview.has(currDay.status)) return new EmptyReviewQueue()

  const result = new Map<Stage, Flashcard[]>()
  flashcards
    .filter((f) => isFlashcardDue(f, currDay))
    .forEach((f) => {
      const stage = getStage(f.stage)
      if (!result.has(stage)) {
        result.set(stage, [f])
      } else {
        result.get(stage)?.push(f)
      }
    })

  const queue = new MultiStageReviewQueue(result)
  queue.shuffle()
  return queue
}

export function createReviewQueueForStages(
  flashcards: Flashcard[],
  stages: Stage[],
  currDay: Chronoday,
): ReviewQueue {
  Log.log(LogTag.LOGIC, `Creating review queue for stages: ${stages.map((s) => s.name).join(', ')}`)
  const stageNameSet = new Set(stages.map((s) => s.name))

  const result: Flashcard[] = []
  if (stageNameSet.has(specialStages.UNKNOWN.name)) {
    result.push(...flashcards.filter((f) => isUnknownFlashcard(f, currDay)))
  }
  if (stageNameSet.has(specialStages.ATTEMPTED.name)) {
    result.push(...flashcards.filter((f) => isAttemptedFlashcard(f, currDay)))
  }
  if (stageNameSet.has(learningStages.S1.name)) {
    result.push(
      ...flashcards.filter(
        (f) =>
          f.stage === learningStages.S1.name &&
          !isFreshFlashcard(f, currDay) &&
          !isReviewedFlashcard(f, currDay),
      ),
    )
  }
  result.push(...flashcards.filter((f) => stageNameSet.has(f.stage)))

  const queue = new MonoStageReviewQueue(result)
  queue.shuffle()
  return queue
}

export function createReviewQueueForFlashcards(
  flashcards: Flashcard[],
  flashcardIds: number[],
): ReviewQueue {
  const ids = new Set(flashcardIds)
  const queue = new MonoStageReviewQueue(flashcards.filter((f) => ids.has(f.id)))
  queue.shuffle()
  return queue
}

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
  if (flashcard.stage === learningStages.S1.name) return !isFreshFlashcard(flashcard, day)
  return hasRestedEnough(flashcard, day)
}

function hasRestedEnough(flashcard: Flashcard, day: Chronoday): boolean {
  const minDays = minDaysInStage.get(flashcard.stage)
  if (minDays === undefined || flashcard.lastReviewDate === undefined) return true
  return toUtcDay(day.chronodate) - toUtcDay(flashcard.lastReviewDate) >= minDays
}

function isFreshFlashcard(flashcard: Flashcard, day: Chronoday): boolean {
  return flashcard.creationDate === day.chronodate
}

function isReviewedFlashcard(flashcard: Flashcard, day: Chronoday): boolean {
  return flashcard.lastReviewDate !== undefined && flashcard.lastReviewDate === day.chronodate
}

export function isUnknownFlashcard(flashcard: Flashcard, day: Chronoday) {
  return flashcard.stage === learningStages.S1.name && isFreshFlashcard(flashcard, day)
}

export function isAttemptedFlashcard(flashcard: Flashcard, day: Chronoday) {
  return flashcard.stage === learningStages.S1.name && isReviewedFlashcard(flashcard, day)
}

export function flashcardStageOn(flashcard: Flashcard, day: Chronoday): Stage {
  if (isUnknownFlashcard(flashcard, day)) return specialStages.UNKNOWN
  if (isAttemptedFlashcard(flashcard, day)) return specialStages.ATTEMPTED
  return getStage(flashcard.stage)
}

export function countFlashcards(flashcards: Flashcard[], stage: Stage, currDay: Chronoday): number {
  if (stage === specialStages.UNKNOWN) {
    return flashcards.filter((f) => isUnknownFlashcard(f, currDay)).length
  } else if (stage === specialStages.ATTEMPTED) {
    return flashcards.filter((f) => isAttemptedFlashcard(f, currDay)).length
  } else if (stage == learningStages.S1) {
    return flashcards.filter(
      (f) =>
        f.stage === learningStages.S1.name &&
        !isFreshFlashcard(f, currDay) &&
        !isReviewedFlashcard(f, currDay),
    ).length
  } else {
    return flashcards.filter((f) => f.stage === stage.name).length
  }
}

export interface ReviewStage {
  stage: string
  count: number
}

export function calcStageReviews(flashcards: Flashcard[], currDay: Chronoday): ReviewStage[] {
  const queue = createReviewQueue(flashcards, currDay)
  return currDay.stages
    .map((v) => stageNameMap.get(v))
    .filter((v) => v !== undefined)
    .sort((a, b) => b.order - a.order)
    .map((stage) => {
      const count = queue.remaining(stage)
      return {
        stage: stage.displayName,
        count: count,
      }
    })
}

const deckEmptyMessages = [
  'Mission complete!',
  'Orbit cleared. Well done!',
  'All cards safely landed!',
  'Deck empty. Time to refuel!',
  'Houston, all clear!',
  'Nothing left in orbit.',
  'Stellar work, astronaut!',
  'Galaxy explored. For today.',
  'Touchdown! All caught up.',
  'Clear skies ahead!',
  'Your brain is in hyperdrive!',
  'One more star in your sky!',
]

const deckNotEmptyMessages = [
  'Docking early? Cards will wait.',
  'Every light-year counts!',
  'Pit stop. Refuel and return!',
  'Cards still in orbit. No rush!',
  'Even rockets need a break.',
  'Houston, we have a pause.',
  'The galaxy will wait for you.',
  'Small step, giant leap!',
  'Brief orbit. Still counts!',
  'Saving fuel for next launch?',
  'Rest up, the stars stay put.',
  'Mission paused, not aborted.',
]

export const deckEmptyMessage = (): string => {
  const index = Math.floor(Math.random() * deckEmptyMessages.length)
  return deckEmptyMessages[index]
}

export const deckNotEmptyMessage = (): string => {
  const index = Math.floor(Math.random() * deckNotEmptyMessages.length)
  return deckNotEmptyMessages[index]
}
