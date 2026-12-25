import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { loadStoresForFlashcardSetId } from '@/utils/store-loading.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useLaunchedFlashcardsStore } from '@/features/gallery/waiting-room/launch-schedule/launched-flashcards-store.ts'
import { chronodayStatuses } from '@/features/flashcards/chrono/chrono-logic.ts'
import {
  sendChronoSyncRequest,
  sendFlashcardAudioMetadataGetRequest,
  sendFlashcardPictureMetadataRequest,
  sendFlashcardSetGetRequest,
  sendFlashcardsGetRequest,
} from '@/api/api-client.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

vi.mock('@/api/api-client.ts', () => ({
  sendChronoSyncRequest: vi.fn(),
  sendFlashcardAudioMetadataGetRequest: vi.fn(),
  sendFlashcardPictureMetadataRequest: vi.fn(),
  sendFlashcardSetGetRequest: vi.fn(),
  sendFlashcardsGetRequest: vi.fn(),
}))
vi.mock('@/api/public-api-client.ts', () => ({ sendLanguagesGetRequest: vi.fn() }))
vi.mock('@/stores/toast-store.ts', () => ({ useSpaceToaster: () => ({ bakeError: vi.fn() }) }))
vi.mock('@/features/flashcards/cookies-ref.ts', () => ({
  selectedSetIdCookie: { value: undefined },
}))

const SET_ID = 1
const set = { id: SET_ID } as FlashcardSet

describe('reloading after a launch', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    vi.mocked(sendFlashcardSetGetRequest).mockResolvedValue({ data: set } as never)
    vi.mocked(sendFlashcardsGetRequest).mockResolvedValue([] as never)
    vi.mocked(sendChronoSyncRequest).mockResolvedValue({
      data: { chronodays: [], currDay: { status: chronodayStatuses.COMPLETED }, dayStreak: 0 },
    } as never)
    vi.mocked(sendFlashcardAudioMetadataGetRequest).mockResolvedValue({ data: [] } as never)
    vi.mocked(sendFlashcardPictureMetadataRequest).mockResolvedValue({ data: [] } as never)

    useFlashcardStore().loadState(set, [])
    const launchedStore = useLaunchedFlashcardsStore()
    launchedStore.loadState(SET_ID)
    launchedStore.consume(SET_ID, 5, 3)
    launchedStore.consume(SET_ID, 6, 10)
  })

  it('should drop the offer once the data is reloaded', async () => {
    const launchedStore = useLaunchedFlashcardsStore()
    expect(launchedStore.launched).toBe(true)
    expect(launchedStore.launchedCount).toBe(10)

    expect(await loadStoresForFlashcardSetId(SET_ID, true)).toBe(true)

    expect(launchedStore.launched).toBe(false)
  })

  it('should keep the offer when the reload fails at the start', async () => {
    vi.mocked(sendFlashcardSetGetRequest).mockRejectedValue(new Error('offline'))

    expect(await loadStoresForFlashcardSetId(SET_ID, true)).toBe(false)

    expect(useLaunchedFlashcardsStore().launched).toBe(true)
  })

  it('should still know the set when the reload fails halfway', async () => {
    vi.mocked(sendFlashcardsGetRequest).mockRejectedValue(new Error('offline'))

    expect(await loadStoresForFlashcardSetId(SET_ID, true)).toBe(false)

    expect(useLaunchedFlashcardsStore().setId).toBe(SET_ID)
  })
})
