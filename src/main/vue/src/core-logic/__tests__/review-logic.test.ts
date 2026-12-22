import { describe, it, expect } from 'vitest'
import {
  calcStageReviews,
  countFlashcards,
  createReviewQueue,
  createReviewQueueForFlashcards,
  createReviewQueueForStages,
  EmptyReviewQueue,
  flashcardStageOn,
  isFlashcardDue,
  MonoStageReviewQueue,
  MultiStageReviewQueue,
  ReviewQueue,
} from '@/core-logic/review-logic.ts'
import { chronodayStatuses } from '@/core-logic/chrono-logic.ts'
import { type Flashcard } from '@/model/flashcard.ts'
import { type Chronoday } from '@/model/chrono.ts'
import { type Stage, learningStages, specialStages } from '@/core-logic/stage-logic.ts'

describe('MultiStageReviewQueue', () => {
  it('should return flashcards from the highest stage first', () => {
    const f21 = flashcard(21, learningStages.S2)
    const f41 = flashcard(41, learningStages.S4)

    const flashcardMap = new Map<Stage, Flashcard[]>([
      [learningStages.S2, [f21]],
      [learningStages.S4, [f41]],
    ])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)

    expect(reviewQueue.next()).toBe(f41)
    expect(reviewQueue.next()).toBe(f21)
    expect(reviewQueue.next()).toBeUndefined()
  })

  it('should return all flashcards from a stage before moving to a lower one', () => {
    const f51 = flashcard(51, learningStages.S5)
    const f52 = flashcard(52, learningStages.S5)
    const f21 = flashcard(21, learningStages.S2)

    const flashcardMap = new Map<Stage, Flashcard[]>([
      [learningStages.S2, [f21]],
      [learningStages.S5, [f51, f52]],
    ])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)

    expect(reviewQueue.next()).toBeOneOf([f51, f52])
    expect(reviewQueue.next()).toBeOneOf([f51, f52])
    expect(reviewQueue.next()).toBe(f21)
    expect(reviewQueue.next()).toBeUndefined()
  })

  it('should return null when the queue becomes empty', () => {
    const f11 = flashcard(11, learningStages.S1)
    const flashcardMap = new Map<Stage, Flashcard[]>([[learningStages.S1, [f11]]])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)

    expect(reviewQueue.next()).toBe(f11)
    expect(reviewQueue.next()).toBeUndefined()
  })

  it('should correctly skip empty stages', () => {
    const f41 = flashcard(41, learningStages.S4)
    const f11 = flashcard(11, learningStages.S1)
    const flashcardMap = new Map<Stage, Flashcard[]>([
      [learningStages.S4, [f41]],
      [learningStages.S3, []],
      [learningStages.S1, [f11]],
    ])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)

    expect(reviewQueue.next()).toBe(f41)
    expect(reviewQueue.next()).toBe(f11)
    expect(reviewQueue.next()).toBeUndefined()
  })

  it('should return null if initialized with an empty map', () => {
    const reviewQueue = new MultiStageReviewQueue(new Map())

    expect(reviewQueue.next()).toBeUndefined()
  })

  it('should look ahead without consuming and across stages', () => {
    const f51 = flashcard(51, learningStages.S5)
    const f31 = flashcard(31, learningStages.S3)
    const f11 = flashcard(11, learningStages.S1)
    const flashcardMap = new Map<Stage, Flashcard[]>([
      [learningStages.S1, [f11]],
      [learningStages.S3, [f31]],
      [learningStages.S5, [f51]],
    ])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)

    expect(reviewQueue.lookahead(3)).toEqual([f51, f31, f11])
    expect(reviewQueue.lookahead(3)).toEqual([f51, f31, f11])
    expect(reviewQueue.remaining()).toBe(3)
    expect(queueResult(reviewQueue)).toEqual([f51, f31, f11])
  })

  it('should look ahead from the current stage after the queue has advanced', () => {
    const f52 = flashcard(52, learningStages.S5)
    const f53 = flashcard(53, learningStages.S5)
    const f21 = flashcard(21, learningStages.S2)
    const flashcardMap = new Map<Stage, Flashcard[]>([
      [learningStages.S2, [f21]],
      [learningStages.S5, [f52, f53]],
    ])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)
    reviewQueue.next()

    expect(reviewQueue.lookahead(2)).toEqual([f53, f21])
    expect(reviewQueue.next()).toBe(f53)
    expect(reviewQueue.lookahead(2)).toEqual([f21])
  })

  it('should skip empty stages when looking ahead', () => {
    const f21 = flashcard(21, learningStages.S2)
    const flashcardMap = new Map<Stage, Flashcard[]>([
      [learningStages.S5, []],
      [learningStages.S4, []],
      [learningStages.S2, [f21]],
    ])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)

    expect(reviewQueue.lookahead(1)).toEqual([f21])
    expect(reviewQueue.next()).toBe(f21)
  })

  it('should return an empty lookahead for a non-positive count', () => {
    const f11 = flashcard(11, learningStages.S1)
    const flashcardMap = new Map<Stage, Flashcard[]>([[learningStages.S1, [f11]]])

    const reviewQueue = new MultiStageReviewQueue(flashcardMap)

    expect(reviewQueue.lookahead(0)).toEqual([])
    expect(reviewQueue.lookahead(-1)).toEqual([])
  })
})

describe('MonoStageReviewQueue', () => {
  it('should return flashcards one by one in the given order', () => {
    const f11 = flashcard(1, learningStages.S1)
    const f12 = flashcard(2, learningStages.S1)
    const f13 = flashcard(3, learningStages.S1)
    const flashcards = [f11, f12, f13]

    const queue = new MonoStageReviewQueue(flashcards)

    expect(queue.next()).toBe(f11)
    expect(queue.next()).toBe(f12)
    expect(queue.next()).toBe(f13)
  })

  it('should return null after the last flashcard has been returned', () => {
    const f11 = flashcard(1, learningStages.S1)
    const flashcards = [f11]

    const queue = new MonoStageReviewQueue(flashcards)

    expect(queue.next()).toBe(f11)
    expect(queue.next()).toBeUndefined()
  })

  it('should return null if initialized with an empty array', () => {
    const queue = new MonoStageReviewQueue([])

    expect(queue.next()).toBeUndefined()
  })

  it('should not affect the original array passed to the constructor', () => {
    const f11 = flashcard(1, learningStages.S1)
    const f12 = flashcard(2, learningStages.S1)
    const originalFlashcards = [f11, f12]

    const queue = new MonoStageReviewQueue(originalFlashcards)
    queue.next()
    queue.next()

    expect(originalFlashcards.length).toBe(2)
  })

  it('shuffle() should change the order of flashcards', () => {
    const f11 = flashcard(1, learningStages.S1)
    const f21 = flashcard(1, learningStages.S2)
    const f31 = flashcard(1, learningStages.S3)
    const f41 = flashcard(1, learningStages.S4)
    const f51 = flashcard(1, learningStages.S5)
    const f61 = flashcard(1, learningStages.S1)
    const f71 = flashcard(1, learningStages.S7)
    const flashcards = [f11, f21, f31, f41, f51, f61, f71]

    const queue = new MonoStageReviewQueue(flashcards)

    const notShuffledResult = queueResult(queue)
    expect(notShuffledResult).toHaveLength(flashcards.length)
    expect(notShuffledResult).toEqual(flashcards)

    const shuffledQueue = new MonoStageReviewQueue(flashcards)
    shuffledQueue.shuffle()

    const shuffledResult = queueResult(shuffledQueue)
    expect(shuffledResult).toHaveLength(flashcards.length)
    expect(shuffledResult).not.toEqual(flashcards)
  })

  it('should return previous flashcard', () => {
    const f11 = flashcard(1, learningStages.S1)
    const f12 = flashcard(2, learningStages.S1)
    const flashcards = [f11, f12]

    const queue = new MonoStageReviewQueue(flashcards)

    expect(queue.prev()).toBeUndefined()
    expect(queue.next()).toBe(f11)
    expect(queue.prev()).toBe(f11)
    expect(queue.next()).toBe(f12)
    expect(queue.next()).toBeUndefined()
    expect(queue.prev()).toBe(f12)
    expect(queue.prev()).toBe(f11)
  })

  it('should not return null after the first flashcard has been returned', () => {
    const f41 = flashcard(1, learningStages.S4)
    const f42 = flashcard(2, learningStages.S4)
    const flashcards = [f41, f42]

    const queue = new MonoStageReviewQueue(flashcards)

    expect(queue.prev()).toBeUndefined()
    expect(queue.next()).toBe(f41)
    expect(queue.prev()).toBe(f41)
    expect(queue.prev()).toBe(f41)
    expect(queue.next()).toBe(f42)
  })

  it('should remove current flashcard and not affect the next one', () => {
    const f31 = flashcard(1, learningStages.S3)
    const f22 = flashcard(2, learningStages.S2)
    const f13 = flashcard(3, learningStages.S1)
    const flashcards = [f31, f22, f13]

    const queue = new MonoStageReviewQueue(flashcards)

    expect(queue.remaining()).toBe(3)
    expect(queue.next()).toBe(f31)
    queue.removeCurrent()
    expect(queue.remaining()).toBe(2)
    expect(queue.prev()).toBe(undefined)
    expect(queue.remaining()).toBe(2)
    expect(queue.next()).toBe(f22)
    expect(queue.next()).toBe(f13)
    expect(queue.remaining()).toBe(0)
    expect(queue.next()).toBeUndefined()
  })

  it('should remove current flashcard if there is only one in the queue', () => {
    const f11 = flashcard(1, learningStages.S1)
    const flashcards = [f11]

    const queue = new MonoStageReviewQueue(flashcards)

    expect(queue.remaining()).toBe(1)
    expect(queue.next()).toBe(f11)
    queue.removeCurrent()
    expect(queue.prev()).toBe(undefined)
    expect(queue.next()).toBe(undefined)
    expect(queue.remaining()).toBe(0)
  })

  it('should look ahead without consuming', () => {
    const f11 = flashcard(1, learningStages.S1)
    const f12 = flashcard(2, learningStages.S1)
    const f13 = flashcard(3, learningStages.S1)

    const queue = new MonoStageReviewQueue([f11, f12, f13])

    expect(queue.lookahead(2)).toEqual([f11, f12])
    expect(queue.lookahead(2)).toEqual([f11, f12])
    expect(queue.next()).toBe(f11)
    expect(queue.lookahead(2)).toEqual([f12, f13])
  })

  it('should clamp the lookahead at the end of the queue', () => {
    const f11 = flashcard(1, learningStages.S1)
    const f12 = flashcard(2, learningStages.S1)

    const queue = new MonoStageReviewQueue([f11, f12])
    queue.next()

    expect(queue.lookahead(5)).toEqual([f12])
    queue.next()
    expect(queue.lookahead(5)).toEqual([])
  })

  it('should keep the lookahead stable across removeCurrent', () => {
    const f11 = flashcard(1, learningStages.S1)
    const f12 = flashcard(2, learningStages.S1)
    const f13 = flashcard(3, learningStages.S1)

    const queue = new MonoStageReviewQueue([f11, f12, f13])
    queue.next()

    expect(queue.lookahead(2)).toEqual([f12, f13])
    queue.removeCurrent()
    expect(queue.lookahead(2)).toEqual([f12, f13])
    expect(queue.next()).toBe(f12)
  })
})

describe('EmptyReviewQueue', () => {
  it('should never look ahead', () => {
    const queue: ReviewQueue = new EmptyReviewQueue()

    expect(queue.lookahead(3)).toEqual([])
  })

  it('should never look behind', () => {
    const queue: ReviewQueue = new EmptyReviewQueue()

    expect(queue.lookbehind(3)).toEqual([])
  })
})

describe('createReviewQueue', () => {
  const day = (stages: string[]): Chronoday => ({
    id: 1,
    chronodate: '2026-03-20',
    seqNumber: 40,
    status: chronodayStatuses.NOT_STARTED,
    stages: stages,
  })

  it('should skip a flashcard that reached its stage too recently', () => {
    const early = reviewedOn(31, learningStages.S3, '2026-03-18')
    const ready = reviewedOn(32, learningStages.S3, '2026-03-17')

    const queue = createReviewQueue([early, ready], day(['S3', 'S1']))

    expect(queueResult(queue)).toEqual([ready])
  })

  it('should apply the rest time of each stage', () => {
    const cards = [
      reviewedOn(41, learningStages.S4, '2026-03-15'),
      reviewedOn(42, learningStages.S4, '2026-03-14'),
      reviewedOn(51, learningStages.S5, '2026-03-09'),
      reviewedOn(52, learningStages.S5, '2026-03-08'),
      reviewedOn(61, learningStages.S6, '2026-02-25'),
      reviewedOn(62, learningStages.S6, '2026-02-24'),
      reviewedOn(71, learningStages.S7, '2026-02-01'),
      reviewedOn(72, learningStages.S7, '2026-01-31'),
    ]

    const queue = createReviewQueue(cards, day(['S7', 'S6', 'S5', 'S4', 'S1']))

    expect(queueResult(queue).map((f) => f.id)).toEqual([72, 62, 52, 42])
  })

  it('should not hold back stage 2 flashcards', () => {
    const card = reviewedOn(21, learningStages.S2, '2026-03-19')

    const queue = createReviewQueue([card], day(['S2', 'S1']))

    expect(queueResult(queue)).toEqual([card])
  })

  it('should keep a flashcard without a review date', () => {
    const card = flashcard(31, learningStages.S3)

    const queue = createReviewQueue([card], day(['S3', 'S1']))

    expect(queueResult(queue)).toEqual([card])
  })

  it('should count only flashcards that are ready', () => {
    const cards = [
      reviewedOn(31, learningStages.S3, '2026-03-19'),
      reviewedOn(32, learningStages.S3, '2026-03-10'),
    ]

    const reviews = calcStageReviews(cards, day(['S3', 'S1']))

    expect(reviews).toEqual([
      { stage: learningStages.S3.displayName, count: 1 },
      { stage: learningStages.S1.displayName, count: 0 },
    ])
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

describe('createReviewQueueForFlashcards', () => {
  it('should hold only the chosen flashcards', () => {
    const cards = [1, 2, 3, 4].map((id) => flashcard(id, specialStages.OUTER_SPACE))

    const queue = createReviewQueueForFlashcards(cards, [4, 2, 99])

    expect(queueResult(queue).map((f) => f.id).sort()).toEqual([2, 4])
  })
})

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

  it('should count a flashcard the server sends without a review date', () => {
    // as the server sends it: null, though the model says undefined
    const card = {
      ...flashcard(32, learningStages.S3),
      lastReviewDate: null,
    } as unknown as Flashcard

    expect(isFlashcardDue(card, day(['S3']))).toBe(true)
  })

  it('should not count a flashcard whose stage the day skips', () => {
    const card = flashcard(31, learningStages.S3)

    expect(isFlashcardDue(card, day(['S2', 'S1']))).toBe(false)
  })

  it('should not count waiting room and attempted flashcards', () => {
    const waiting = flashcard(11, specialStages.WAITING_ROOM)
    const attempted = { ...reviewedOn(12, learningStages.S1, '2026-03-20'), creationDate: '2026-03-01' }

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

describe('createReviewQueueForStages', () => {
  const today: Chronoday = {
    id: 1,
    chronodate: '2026-03-20',
    seqNumber: 40,
    status: chronodayStatuses.NOT_STARTED,
    stages: [],
  }
  const waiting = flashcard(1, specialStages.WAITING_ROOM)
  const attempted = { ...reviewedOn(2, learningStages.S1, '2026-03-20'), creationDate: '2026-03-01' }
  const s1 = { ...reviewedOn(3, learningStages.S1, '2026-03-19'), creationDate: '2026-03-01' }
  const outer = flashcard(4, specialStages.OUTER_SPACE)
  const cards = [waiting, attempted, s1, outer]

  it('should hold each flashcard of the chosen stages once', () => {
    const queue = createReviewQueueForStages(
      cards,
      [specialStages.WAITING_ROOM, specialStages.ATTEMPTED, learningStages.S1],
      today,
    )

    expect(queueResult(queue).map((f) => f.id).sort()).toEqual([1, 2, 3])
  })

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
    frontSide: undefined,
    backSide: undefined,
    stage: stage.name,
    timesReviewed: 0,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: new Date().toString(),
  }
}

function queueResult(queue: ReviewQueue): Flashcard[] {
  const array: Flashcard[] = []
  let next
  while ((next = queue.next()) !== undefined) {
    array.push(next)
  }
  return array
}
