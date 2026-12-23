import { describe, it, expect } from 'vitest'
import {
  createGalleryComparator,
  formatDateAge,
  gallerySortBadge,
  type GallerySortSettings,
  groupGalleryFlashcards,
  parseGallerySortSettings,
  sortGalleryFlashcards,
} from '@/utils/gallery-sort.ts'
import { type Flashcard } from '@/model/flashcard.ts'
import { type Stage, allStages, learningStages } from '@/core-logic/stage-logic.ts'

describe('createGalleryComparator', () => {
  it('should keep the creation order without a sort', () => {
    const cards = [flashcard(3), flashcard(1), flashcard(2)]

    expect(ids(cards.sort(createGalleryComparator(undefined)))).toEqual([1, 2, 3])
  })

  it('should sort by the front side ignoring case and reading numbers as numbers', () => {
    const cards = [
      flashcard(1, { frontSide: 'banana' }),
      flashcard(2, { frontSide: 'Apple' }),
      flashcard(3, { frontSide: 'item 10' }),
      flashcard(4, { frontSide: 'item 9' }),
    ]

    const sorted = cards.sort(createGalleryComparator({ key: 'alphabetical', direction: 'asc' }))

    expect(ids(sorted)).toEqual([2, 1, 4, 3])
  })

  it('should put the flashcards without a value last in either direction', () => {
    const cards = [
      flashcard(1, { lastReviewDate: '2026-03-01' }),
      flashcard(2),
      flashcard(3, { lastReviewDate: '2026-03-05' }),
    ]

    const asc = [...cards].sort(createGalleryComparator({ key: 'lastReviewed', direction: 'asc' }))
    const desc = [...cards].sort(
      createGalleryComparator({ key: 'lastReviewed', direction: 'desc' }),
    )

    expect(ids(asc)).toEqual([1, 3, 2])
    expect(ids(desc)).toEqual([3, 1, 2])
  })

  it('should put the flashcards the server sends without a review date last', () => {
    const cards = [
      neverReviewedFromServer(flashcard(1)),
      flashcard(2, { lastReviewDate: '2026-03-05' }),
      neverReviewedFromServer(flashcard(3)),
      flashcard(4, { lastReviewDate: '2026-03-01' }),
    ]

    const asc = [...cards].sort(createGalleryComparator({ key: 'lastReviewed', direction: 'asc' }))
    const desc = [...cards].sort(
      createGalleryComparator({ key: 'lastReviewed', direction: 'desc' }),
    )

    expect(ids(asc)).toEqual([4, 2, 1, 3])
    expect(ids(desc)).toEqual([2, 4, 1, 3])
  })

  it('should keep the creation order of the flashcards that tie in either direction', () => {
    const cards = [
      flashcard(3, { timesReviewed: 2 }),
      flashcard(1, { timesReviewed: 2 }),
      flashcard(2, { timesReviewed: 5 }),
    ]

    const sorted = cards.sort(createGalleryComparator({ key: 'timesReviewed', direction: 'desc' }))

    expect(ids(sorted)).toEqual([2, 1, 3])
  })

  it('should put the newest flashcards first when sorted by creation descending', () => {
    const cards = [flashcard(1), flashcard(3), flashcard(2)]

    const sorted = cards.sort(createGalleryComparator({ key: 'created', direction: 'desc' }))

    expect(ids(sorted)).toEqual([3, 2, 1])
  })
})

describe('sortGalleryFlashcards', () => {
  it('should sort a copy and leave the flashcards as they are', () => {
    const cards = [flashcard(1, { timesReviewed: 1 }), flashcard(2, { timesReviewed: 3 })]

    const sorted = sortGalleryFlashcards(cards, { key: 'timesReviewed', direction: 'desc' })

    expect(ids(sorted)).toEqual([2, 1])
    expect(ids(cards)).toEqual([1, 2])
  })
})

describe('groupGalleryFlashcards', () => {
  const s1 = learningStages.S1
  const s2 = learningStages.S2
  const s3 = learningStages.S3
  const stageOf = (stages: Map<number, Stage>) => (f: Flashcard) => stages.get(f.id)!

  it('should keep the stage order without a sort', () => {
    const cards = [flashcard(1), flashcard(2), flashcard(3)]
    const stages = new Map([
      [1, s3],
      [2, s1],
      [3, s1],
    ])

    const groups = groupGalleryFlashcards(cards, stageOf(stages), allStages, undefined)

    expect(groups.map((g) => g.stage)).toEqual([s1, s3])
  })

  it('should put the group with the first flashcard on top', () => {
    const cards = [
      flashcard(1, { timesReviewed: 1 }),
      flashcard(2, { timesReviewed: 9 }),
      flashcard(3, { timesReviewed: 4 }),
      flashcard(4, { timesReviewed: 7 }),
    ]
    const stages = new Map([
      [1, s1],
      [2, s2],
      [3, s3],
      [4, s1],
    ])

    const groups = groupGalleryFlashcards(cards, stageOf(stages), allStages, {
      key: 'timesReviewed',
      direction: 'desc',
    })

    expect(groups.map((g) => g.stage)).toEqual([s2, s1, s3])
    expect(ids(groups[1].flashcards)).toEqual([4, 1])
  })

  it('should keep the stage order of the groups that tie', () => {
    const cards = [flashcard(1), flashcard(2)]
    const stages = new Map([
      [1, s3],
      [2, s1],
    ])

    const groups = groupGalleryFlashcards(cards, stageOf(stages), allStages, {
      key: 'lastReviewed',
      direction: 'asc',
    })

    expect(groups.map((g) => g.stage)).toEqual([s1, s3])
  })
})

describe('formatDateAge', () => {
  it.each([
    ['2026-03-20', 'today'],
    ['2026-03-17', '3d'],
    ['2026-03-06', '2w'],
    ['2026-01-01', '2mo'],
    ['2024-03-01', '2y'],
  ])('should show %s as %s', (date, age) => {
    expect(formatDateAge(date, '2026-03-20')).toBe(age)
  })
})

describe('gallerySortBadge', () => {
  it('should show the first letter of the front side when sorted alphabetically', () => {
    const badge = gallerySortBadge(
      flashcard(1, { frontSide: '  łódź' }),
      { key: 'alphabetical', direction: 'asc' },
      '2026-03-20',
    )

    expect(badge).toEqual({ text: 'Ł' })
  })

  it('should show Never for a flashcard that was never reviewed', () => {
    const sort = { key: 'lastReviewed', direction: 'asc' } as const

    const fromServer = gallerySortBadge(neverReviewedFromServer(flashcard(1)), sort, '2026-03-20')
    const local = gallerySortBadge(flashcard(2), sort, '2026-03-20')

    expect(fromServer?.text).toBe('Never')
    expect(local?.text).toBe('Never')
  })
})

describe('parseGallerySortSettings', () => {
  it.each<GallerySortSettings>([
    { sort: { key: 'created', direction: 'desc' }, grouped: false, badges: true },
    { sort: undefined, grouped: true, badges: false },
  ])('should read back the saved settings %o', (settings) => {
    expect(parseGallerySortSettings(JSON.stringify(settings))).toEqual(settings)
  })

  it.each([
    undefined,
    '',
    'not json',
    'null',
    '{"grouped":true}',
    '{"grouped":"true","badges":true}',
    '{"sort":{"key":"removedKey","direction":"asc"},"grouped":true,"badges":true}',
    '{"sort":{"key":"created","direction":"up"},"grouped":true,"badges":true}',
  ])('should ignore %s', (value) => {
    expect(parseGallerySortSettings(value)).toBeUndefined()
  })
})

function ids(flashcards: Flashcard[]): number[] {
  return flashcards.map((f) => f.id)
}

/** As the server sends it: null, though the model says undefined */
function neverReviewedFromServer(card: Flashcard): Flashcard {
  return { ...card, lastReviewDate: null } as unknown as Flashcard
}

function flashcard(
  id: number,
  changes: Partial<Omit<Flashcard, 'reviewHistory'>> & { history?: string[] } = {},
): Flashcard {
  const { history = [], ...rest } = changes
  return {
    id: id,
    frontSide: undefined,
    backSide: undefined,
    stage: learningStages.S1.name,
    timesReviewed: 0,
    timesAttempted: 0,
    reviewHistory: {
      history: history.map((stage) => ({ stage, reviewDate: '2026-03-01' })),
    },
    creationDate: '2026-03-01',
    ...rest,
  }
}
