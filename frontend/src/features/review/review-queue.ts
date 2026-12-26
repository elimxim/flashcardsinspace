import type { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import {
  getStage,
  learningStages,
  Stage,
  stageNameMap,
  stageOrderMap,
} from '@/features/flashcards/flashcard-stages.ts'
import type { Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { shuffle } from '@/shared/random.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { chronodayStatusesToStartReview } from '@/features/flashcards/chrono/chrono-logic.ts'

import { flashcardStageOn, isFlashcardDue } from '@/features/flashcards/flashcard-due.ts'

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
  const result = flashcards.filter((f) => stageNameSet.has(flashcardStageOn(f, currDay).name))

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
