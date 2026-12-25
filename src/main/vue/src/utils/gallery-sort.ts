import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { type Stage, } from '@/features/flashcards/flashcard-stages.ts'
import { toUtcDay } from '@/utils/utils.ts'

export type GallerySortKey =
  'alphabetical' | 'timesReviewed' | 'timesAttempted' | 'created' | 'lastReviewed'

export type GallerySortDirection = 'asc' | 'desc'

export interface GallerySort {
  key: GallerySortKey
  direction: GallerySortDirection
}

export interface GallerySortSettings {
  sort?: GallerySort
  grouped: boolean
  badges: boolean
}

export interface GallerySortOption {
  key: GallerySortKey
  label: string
  icon: string
  ascLabel: string
  descLabel: string
  defaultDirection: GallerySortDirection
}

export const gallerySortOptions: GallerySortOption[] = [
  {
    key: 'alphabetical',
    label: 'Alphabetical',
    icon: 'fa-solid fa-font',
    ascLabel: 'A–Z',
    descLabel: 'Z–A',
    defaultDirection: 'asc',
  },
  {
    key: 'timesReviewed',
    label: 'Times reviewed',
    icon: 'fa-solid fa-eye',
    ascLabel: 'Fewest',
    descLabel: 'Most',
    defaultDirection: 'desc',
  },
  {
    key: 'timesAttempted',
    label: 'Times attempted',
    icon: 'fa-solid fa-rotate-left',
    ascLabel: 'Fewest',
    descLabel: 'Most',
    defaultDirection: 'desc',
  },
  {
    key: 'created',
    label: 'Created',
    icon: 'fa-solid fa-seedling',
    ascLabel: 'Oldest',
    descLabel: 'Newest',
    defaultDirection: 'asc',
  },
  {
    key: 'lastReviewed',
    label: 'Last reviewed',
    icon: 'fa-solid fa-clock-rotate-left',
    ascLabel: 'Earliest',
    descLabel: 'Latest',
    defaultDirection: 'asc',
  },
]

export const gallerySortOptionMap = new Map(gallerySortOptions.map((o) => [o.key, o]))

export interface GalleryGroup {
  stage: Stage
  flashcards: Flashcard[]
}

export interface GallerySortBadge {
  icon?: string
  text: string
}

function createCollator(locale: string | undefined): Intl.Collator {
  try {
    return new Intl.Collator(locale, { sensitivity: 'base', numeric: true })
  } catch {
    return new Intl.Collator(undefined, { sensitivity: 'base', numeric: true })
  }
}

function frontText(flashcard: Flashcard): string | undefined {
  const text = flashcard.frontSide?.trim()
  return text ? text : undefined
}

function sortValue(flashcard: Flashcard, key: GallerySortKey): string | number | undefined {
  switch (key) {
    case 'alphabetical':
      return frontText(flashcard)
    case 'timesReviewed':
      return flashcard.timesReviewed
    case 'timesAttempted':
      return flashcard.timesAttempted
    case 'created':
      return flashcard.id
    case 'lastReviewed':
      return flashcard.lastReviewDate || undefined
  }
}

function createValueComparator(
  sort: GallerySort,
  locale: string | undefined,
): (a: Flashcard, b: Flashcard) => number {
  const collator = createCollator(locale)
  const sign = sort.direction === 'asc' ? 1 : -1

  return (a, b) => {
    const valueA = sortValue(a, sort.key)
    const valueB = sortValue(b, sort.key)
    if (valueA === undefined || valueB === undefined) {
      if (valueA === valueB) return 0
      return valueA === undefined ? 1 : -1
    }
    if (typeof valueA === 'string' && typeof valueB === 'string') {
      return sign * collator.compare(valueA, valueB)
    }
    return sign * (valueA < valueB ? -1 : valueA > valueB ? 1 : 0)
  }
}

/**
 * Flashcards without a value (no front text, never reviewed) go last in either direction;
 * ties keep the creation (id) order.
 */
export function createGalleryComparator(
  sort: GallerySort | undefined,
  locale?: string,
): (a: Flashcard, b: Flashcard) => number {
  if (!sort) return (a, b) => a.id - b.id
  const compareValues = createValueComparator(sort, locale)
  return (a, b) => compareValues(a, b) || a.id - b.id
}

export function sortGalleryFlashcards(
  flashcards: Flashcard[],
  sort: GallerySort | undefined,
  locale?: string,
): Flashcard[] {
  return [...flashcards].sort(createGalleryComparator(sort, locale))
}

/**
 * Groups the flashcards by stage and sorts each group. Without a sort the groups keep
 * the stage order; with one, the group whose first flashcard comes first goes on top,
 * and groups that tie keep the stage order.
 */
export function groupGalleryFlashcards(
  flashcards: Flashcard[],
  stageOf: (flashcard: Flashcard) => Stage,
  stageOrder: Stage[],
  sort: GallerySort | undefined,
  locale?: string,
): GalleryGroup[] {
  const groups = new Map<Stage, Flashcard[]>()
  flashcards.forEach((flashcard) => {
    const stage = stageOf(flashcard)
    const group = groups.get(stage)
    if (group) {
      group.push(flashcard)
    } else {
      groups.set(stage, [flashcard])
    }
  })

  const compare = createGalleryComparator(sort, locale)
  const sorted = stageOrder
    .filter((stage) => groups.has(stage))
    .map((stage) => ({ stage, flashcards: groups.get(stage)!.sort(compare) }))

  if (!sort) return sorted

  const compareValues = createValueComparator(sort, locale)
  return sorted.sort((a, b) => compareValues(a.flashcards[0], b.flashcards[0]))
}

export function formatDateAge(date: string, today: string): string {
  const days = Math.max(0, toUtcDay(today) - toUtcDay(date))
  if (days === 0) return 'today'
  if (days < 7) return `${days}d`
  if (days < 30) return `${Math.floor(days / 7)}w`
  if (days < 365) return `${Math.floor(days / 30)}mo`
  return `${Math.floor(days / 365)}y`
}

export function gallerySortBadge(
  flashcard: Flashcard,
  sort: GallerySort | undefined,
  today: string,
): GallerySortBadge | undefined {
  if (!sort) return undefined
  const icon = gallerySortOptionMap.get(sort.key)!.icon
  switch (sort.key) {
    case 'alphabetical': {
      const text = frontText(flashcard)
      return text ? { text: [...text][0].toLocaleUpperCase() } : undefined
    }
    case 'timesReviewed':
      return { icon, text: String(flashcard.timesReviewed) }
    case 'timesAttempted':
      return { icon, text: String(flashcard.timesAttempted) }
    case 'created':
      return { icon, text: formatDateAge(flashcard.creationDate, today) }
    case 'lastReviewed':
      return {
        icon,
        text: flashcard.lastReviewDate ? formatDateAge(flashcard.lastReviewDate, today) : 'Never',
      }
  }
}

export function parseGallerySortSettings(
  value: string | undefined,
): GallerySortSettings | undefined {
  if (!value) return undefined
  try {
    const { sort, grouped, badges } = JSON.parse(value) as Partial<GallerySortSettings>
    if (typeof grouped !== 'boolean' || typeof badges !== 'boolean') return undefined
    if (sort && !isGallerySort(sort)) return undefined
    return { sort, grouped, badges }
  } catch {
    return undefined
  }
}

function isGallerySort(sort: GallerySort): boolean {
  return gallerySortOptionMap.has(sort.key) && ['asc', 'desc'].includes(sort.direction)
}
