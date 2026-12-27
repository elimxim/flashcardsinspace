import { computed, type ComputedRef } from 'vue'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { type Chronoday } from '@/features/flashcards/chrono/chrono.ts'
import {
  type Stage,
  specialStages,

} from '@/features/flashcards/flashcard-stages.ts'
import { nextChronoday } from '@/features/flashcards/chrono/chrono-logic.ts'
import { useChronoStore } from '@/features/flashcards/chrono/chrono-store.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'

import { flashcardStageOn, isFlashcardDue } from '@/features/flashcards/flashcard-due.ts'

export interface GalleryFilter {
  selected: boolean
  waitingRoom: boolean
  attempted: boolean
  stages: string[]
  outerSpace: boolean
  pictures: boolean
  audio: boolean
  dueToday: boolean
  dueTomorrow: boolean
  text: string
}

export function emptyGalleryFilter(): GalleryFilter {
  return {
    selected: false,
    waitingRoom: false,
    attempted: false,
    stages: [],
    outerSpace: false,
    pictures: false,
    audio: false,
    dueToday: false,
    dueTomorrow: false,
    text: '',
  }
}

export function isEmptyGalleryFilter(filter: GalleryFilter): boolean {
  const { stages, text, ...toggles } = filter
  return (
    stages.length === 0 &&
    text.trim().length === 0 &&
    Object.values(toggles).every((on) => !on)
  )
}

export type GalleryFilterGroup = 'selected' | 'stages' | 'due' | 'pictures' | 'audio'

export interface GalleryFilterContext {
  selectedIds: Set<number>
  today: Chronoday
  tomorrow: Chronoday | undefined
  hasPicture: (flashcardId: number) => boolean
  hasAudio: (flashcardId: number) => boolean
}

export interface GalleryFilterCounts {
  stages: Map<string, number>
  selected: number
  dueToday: number
  dueTomorrow: number
  pictures: number
  audio: number
}

function isStageShown(stage: Stage, filter: GalleryFilter): boolean {
  const { waitingRoom, attempted, stages, outerSpace } = filter
  if (!waitingRoom && !attempted && stages.length === 0 && !outerSpace) return true
  if (stage === specialStages.WAITING_ROOM) return waitingRoom
  if (stage === specialStages.ATTEMPTED) return attempted
  if (stage === specialStages.OUTER_SPACE) return outerSpace
  return stages.includes(stage.name)
}

function isDueShown(
  flashcard: Flashcard,
  filter: GalleryFilter,
  context: GalleryFilterContext,
): boolean {
  const { dueToday, dueTomorrow } = filter
  if (!dueToday && !dueTomorrow) return true
  const { today, tomorrow } = context
  return (
    (dueToday && isFlashcardDue(flashcard, today)) ||
    (dueTomorrow && tomorrow !== undefined && isFlashcardDue(flashcard, tomorrow))
  )
}

function isTextShown(flashcard: Flashcard, filter: GalleryFilter): boolean {
  const text = filter.text.trim().toLocaleLowerCase()
  if (text.length === 0) return true
  return [flashcard.frontSide, flashcard.backSide].some((side) =>
    side?.toLocaleLowerCase().includes(text),
  )
}

export function matchesGalleryFilter(
  flashcard: Flashcard,
  filter: GalleryFilter,
  context: GalleryFilterContext,
  skipped?: GalleryFilterGroup,
): boolean {
  if (!isTextShown(flashcard, filter)) return false
  if (skipped !== 'selected' && filter.selected && !isSelected(flashcard, context)) return false
  if (skipped !== 'pictures' && filter.pictures && !context.hasPicture(flashcard.id)) return false
  if (skipped !== 'audio' && filter.audio && !context.hasAudio(flashcard.id)) return false
  if (skipped !== 'due' && !isDueShown(flashcard, filter, context)) return false
  if (skipped !== 'stages') {
    return isStageShown(flashcardStageOn(flashcard, context.today), filter)
  }
  return true
}

export function countGalleryFilter(
  flashcards: Flashcard[],
  filter: GalleryFilter,
  context: GalleryFilterContext,
): GalleryFilterCounts {
  const matching = (skipped: GalleryFilterGroup) =>
    flashcards.filter((flashcard) => matchesGalleryFilter(flashcard, filter, context, skipped))

  const stages = new Map<string, number>()
  matching('stages').forEach((flashcard) => {
    const name = flashcardStageOn(flashcard, context.today).name
    stages.set(name, (stages.get(name) ?? 0) + 1)
  })

  const { today, tomorrow } = context
  const due = matching('due')

  return {
    stages,
    selected: matching('selected').filter((f) => isSelected(f, context)).length,
    dueToday: due.filter((f) => isFlashcardDue(f, today)).length,
    dueTomorrow: tomorrow ? due.filter((f) => isFlashcardDue(f, tomorrow)).length : 0,
    pictures: matching('pictures').filter((f) => context.hasPicture(f.id)).length,
    audio: matching('audio').filter((f) => context.hasAudio(f.id)).length,
  }
}

export function useGalleryFilterContext(
  selectedIds: () => number[],
): ComputedRef<GalleryFilterContext> {
  const chronoStore = useChronoStore()
  const pictureStore = usePictureStore()
  const audioStore = useAudioStore()

  return computed(() => ({
    selectedIds: new Set(selectedIds()),
    today: chronoStore.currDay,
    tomorrow: nextChronoday(chronoStore.chronodays, chronoStore.currDay),
    hasPicture: (flashcardId: number) => pictureStore.hasPicture(flashcardId),
    hasAudio: (flashcardId: number) => audioStore.hasAudio(flashcardId),
  }))
}

const isSelected = (flashcard: Flashcard, context: GalleryFilterContext) =>
  context.selectedIds.has(flashcard.id)
