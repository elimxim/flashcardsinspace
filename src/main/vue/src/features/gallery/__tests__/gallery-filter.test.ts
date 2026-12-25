import { describe, it, expect } from 'vitest'
import {
  type GalleryFilter,
  type GalleryFilterContext,
  countGalleryFilter,
  emptyGalleryFilter,
  isEmptyGalleryFilter,
  matchesGalleryFilter,
} from '@/features/gallery/gallery-filter.ts'
import { chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { type Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import { type Stage, learningStages, specialStages } from '@/features/flashcards/flashcard-stages.ts'

const today: Chronoday = {
  id: 1,
  chronodate: '2026-03-20',
  seqNumber: 40,
  status: chronodayStatuses.NOT_STARTED,
  stages: ['S2', 'S1'],
}

const tomorrow: Chronoday = {
  id: 2,
  chronodate: '2026-03-21',
  seqNumber: 41,
  status: chronodayStatuses.NOT_STARTED,
  stages: ['S3', 'S1'],
}

const waiting = flashcard(1, specialStages.WAITING_ROOM)
const s1 = flashcard(2, learningStages.S1)
const s2 = flashcard(3, learningStages.S2)
const s3 = flashcard(4, learningStages.S3)
const flashcards = [waiting, s1, s2, s3]

function context(media: { pictures?: number[]; audio?: number[]; selected?: number[] } = {}) {
  return {
    selectedIds: new Set(media.selected ?? []),
    today: today,
    tomorrow: tomorrow,
    hasPicture: (id: number) => (media.pictures ?? []).includes(id),
    hasAudio: (id: number) => (media.audio ?? []).includes(id),
  } satisfies GalleryFilterContext
}

function filter(changes: Partial<GalleryFilter>): GalleryFilter {
  return { ...emptyGalleryFilter(), ...changes }
}

describe('matchesGalleryFilter', () => {
  it('should show every flashcard with an empty filter', () => {
    const shown = flashcards.filter((f) => matchesGalleryFilter(f, emptyGalleryFilter(), context()))

    expect(shown).toEqual(flashcards)
  })

  it('should show a flashcard in any of the chosen stages', () => {
    const stages = filter({ waitingRoom: true, stages: ['S3'] })

    const shown = flashcards.filter((f) => matchesGalleryFilter(f, stages, context()))

    expect(shown).toEqual([waiting, s3])
  })

  it('should show only flashcards that have both a picture and audio', () => {
    const media = context({ pictures: [2, 3], audio: [3, 4] })

    const shown = flashcards.filter((f) =>
      matchesGalleryFilter(f, filter({ pictures: true, audio: true }), media),
    )

    expect(shown).toEqual([s2])
  })

  it('should show a flashcard due on either chosen day', () => {
    const outerSpace = flashcard(5, specialStages.OUTER_SPACE)
    const due = filter({ dueToday: true, dueTomorrow: true })

    const shown = [s2, s3, outerSpace].filter((f) => matchesGalleryFilter(f, due, context()))

    expect(shown).toEqual([s2, s3])
  })

  it('should show a flashcard whose front or back side contains the text, ignoring case', () => {
    const cat = { ...s1, frontSide: 'Cat', backSide: 'Kot' }
    const dog = { ...s2, frontSide: 'Dog', backSide: 'Pies' }
    const kitten = { ...s3, frontSide: 'Kitten', backSide: 'Kotek' }

    const shown = [cat, dog, kitten].filter((f) =>
      matchesGalleryFilter(f, filter({ text: '  KOT ' }), context()),
    )

    expect(shown).toEqual([cat, kitten])
  })
})

describe('countGalleryFilter', () => {
  it('should not narrow the stage counts by the chosen stages', () => {
    const counts = countGalleryFilter(flashcards, filter({ waitingRoom: true }), context())

    expect(counts.stages.get(specialStages.WAITING_ROOM.name)).toBe(1)
    expect(counts.stages.get(learningStages.S3.name)).toBe(1)
  })

  it('should narrow the stage counts by the other filters', () => {
    const counts = countGalleryFilter(flashcards, filter({ audio: true }), context({ audio: [4] }))

    expect(counts.stages.get(learningStages.S2.name)).toBeUndefined()
    expect(counts.stages.get(learningStages.S3.name)).toBe(1)
  })

  it('should narrow the picture count by the audio filter', () => {
    const media = context({ pictures: [2, 3], audio: [3, 4] })

    const counts = countGalleryFilter(flashcards, filter({ audio: true }), media)

    expect(counts.pictures).toBe(1)
    expect(counts.audio).toBe(2)
  })

  it('should count due flashcards by the other filters but not by the other day', () => {
    const counts = countGalleryFilter(
      flashcards,
      filter({ dueToday: true, stages: ['S3'] }),
      context(),
    )

    expect(counts.dueToday).toBe(0)
    expect(counts.dueTomorrow).toBe(1)
  })

  it('should count the selected flashcards that the other filters show', () => {
    const counts = countGalleryFilter(
      flashcards,
      filter({ stages: ['S2'] }),
      context({ selected: [2, 3] }),
    )

    expect(counts.selected).toBe(1)
  })

  it('should narrow the stage counts by the text', () => {
    const cards = [{ ...s1, frontSide: 'Cat' }, { ...s2, frontSide: 'Dog' }]

    const counts = countGalleryFilter(cards, filter({ text: 'cat' }), context())

    expect(counts.stages.get(learningStages.S1.name)).toBe(1)
    expect(counts.stages.get(learningStages.S2.name)).toBeUndefined()
  })
})

function flashcard(id: number, stage: Stage): Flashcard {
  return {
    id: id,
    frontSide: null,
    backSide: null,
    stage: stage.name,
    timesReviewed: 0,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: '2026-03-01',
    lastReviewDate: null,
    lastUpdatedAt: null,
  }
}

describe('isEmptyGalleryFilter', () => {
  it('is empty with nothing switched on and only spaces searched', () => {
    expect(isEmptyGalleryFilter(emptyGalleryFilter())).toBe(true)
    expect(isEmptyGalleryFilter({ ...emptyGalleryFilter(), text: '  ' })).toBe(true)
  })

  it('is not empty with any toggle, stage or search text', () => {
    expect(isEmptyGalleryFilter({ ...emptyGalleryFilter(), audio: true })).toBe(false)
    expect(isEmptyGalleryFilter({ ...emptyGalleryFilter(), selected: true })).toBe(false)
    expect(isEmptyGalleryFilter({ ...emptyGalleryFilter(), stages: ['S2'] })).toBe(false)
    expect(isEmptyGalleryFilter({ ...emptyGalleryFilter(), text: 'moon' })).toBe(false)
  })
})
