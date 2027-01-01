import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia, getActivePinia } from 'pinia'
import { AxiosHeaders, AxiosResponse } from 'axios'
import { destroyReviewStore, useReviewStore } from '@/features/review/review-store.ts'
import { ReviewSessionType } from '@/features/review/review-session.ts'
import { Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { learningStages } from '@/features/flashcards/flashcard-stages.ts'
import { flashcardSides } from '@/features/flashcards/flashcard-logic.ts'
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { sendFlashcardAudioGetRequest } from '@/features/flashcards/audio/audio-api.ts'
import { sendFlashcardPictureGetRequest } from '@/features/flashcards/picture/picture-api.ts'
import { ref } from 'vue'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { MonoStageReviewQueue } from '@/features/review/review-queue.ts'

vi.mock(import('@/features/flashcards/audio/audio-api.ts'), () => ({
  sendFlashcardAudioGetRequest: vi.fn(),
}))
vi.mock(import('@/features/flashcards/picture/picture-api.ts'), () => ({
  sendFlashcardPictureGetRequest: vi.fn(),
}))

const audioGet = vi.mocked(sendFlashcardAudioGetRequest)
const pictureGet = vi.mocked(sendFlashcardPictureGetRequest)

const flashcardSet: FlashcardSet = {
  id: 40,
  name: 'set',
  status: 'ACTIVE',
  languageId: 1,
  createdAt: new Date(),
  startedAt: null,
  lastUpdatedAt: null,
}

const flashcardSetRef = ref(flashcardSet)

function flashcard(id: number): Flashcard {
  return {
    id: id,
    frontSide: null,
    backSide: null,
    stage: learningStages.S1.name,
    timesReviewed: 0,
    timesAttempted: 0,
    reviewHistory: { history: [] },
    creationDate: new Date().toString(),
    lastReviewDate: null,
    lastUpdatedAt: null,
  }
}

function blobResponse(blob: Blob): AxiosResponse<Blob> {
  return {
    data: blob,
    status: 200,
    statusText: 'OK',
    headers: { 'x-audio-id': '1' },
    config: { headers: new AxiosHeaders() },
  }
}

function loadFrontAudioMetadata(flashcardIds: number[]) {
  useAudioStore().loadState(
    flashcardIds.map((id) => ({
      audioId: id * 10,
      flashcardId: id,
      flashcardSide: flashcardSides.FRONT,
    })),
  )
  usePictureStore().loadState([])
}

function reviewStore() {
  return useReviewStore(ReviewSessionType.QUIZ, flashcardSetRef)
}

describe('review-store media', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    pictureGet.mockResolvedValue(blobResponse(new Blob(['picture'])))
    audioGet.mockResolvedValue(blobResponse(new Blob(['audio'])))
  })

  it('should serve the first flashcard from work the window already started', async () => {
    loadFrontAudioMetadata([1, 2, 3])
    const store = reviewStore()

    store.loadState(new MonoStageReviewQueue([flashcard(1), flashcard(2), flashcard(3)]))
    await store.nextFlashcard()

    // the flashcard on screen was fetched exactly once, by the window
    const currentId = store.currFlashcard?.id
    expect(audioGet.mock.calls.filter((call) => call[1] === currentId).length).toBe(1)
    expect(store.frontSideAudio).toBeDefined()
  })

  it('should keep the window topped up as the review advances', async () => {
    loadFrontAudioMetadata([1, 2, 3, 4])
    const store = reviewStore()
    store.loadState(
      new MonoStageReviewQueue([flashcard(1), flashcard(2), flashcard(3), flashcard(4)]),
    )

    await store.nextFlashcard()
    await store.nextFlashcard()

    // the flashcard on screen plus the next two are all covered
    const wanted = [store.currFlashcard!.id, ...store.reviewQueue.lookahead(2).map((f) => f.id)]
    await vi.waitFor(() => {
      const requested = audioGet.mock.calls.map((call) => call[1])
      wanted.forEach((id) => expect(requested).toContain(id))
    })
  })

  it('should never request the same flashcard twice', async () => {
    loadFrontAudioMetadata([1, 2, 3])
    const store = reviewStore()

    store.loadState(new MonoStageReviewQueue([flashcard(1), flashcard(2), flashcard(3)]))
    await store.nextFlashcard()
    await store.nextFlashcard()
    await store.nextFlashcard()

    const requested = audioGet.mock.calls.map((call) => call[1])
    expect(requested.length).toBe(new Set(requested).size)
  })

  it('should not let a slow fetch paint its media onto a later flashcard', async () => {
    // the first flashcard's audio never arrives until we say so
    loadFrontAudioMetadata([1, 2])
    const secondBlob = new Blob(['second'])
    let resolveFirst: (response: AxiosResponse<Blob>) => void = () => {}
    let calls = 0
    audioGet.mockImplementation(() => {
      calls = calls + 1
      if (calls === 1) {
        return new Promise<AxiosResponse<Blob>>((resolve) => {
          resolveFirst = resolve
        })
      }
      return Promise.resolve(blobResponse(secondBlob))
    })

    const store = reviewStore()
    store.loadState(new MonoStageReviewQueue([flashcard(1), flashcard(2)]))
    await vi.waitFor(() => expect(audioGet).toHaveBeenCalled())

    // the user advances twice before that audio lands
    const first = store.nextFlashcard()
    const slowId = store.currFlashcard?.id
    const second = store.nextFlashcard()
    resolveFirst(blobResponse(new Blob(['first'])))
    await Promise.all([first, second])

    expect(store.currFlashcard?.id).not.toBe(slowId)
    expect(store.frontSideAudio).toBe(secondBlob)
  })

  it('should not count a removed flashcard, as seen or in total', async () => {
    const store = useReviewStore(ReviewSessionType.OUTER_SPACE, flashcardSetRef)
    store.loadState(new MonoStageReviewQueue([1, 2, 3].map(flashcard)))
    await store.nextFlashcard()
    const first = store.currFlashcard?.id
    await store.removeCurrentFlashcard()
    expect(store.currFlashcard?.id).not.toBe(first)
    expect([store.flashcardsTotal, store.flashcardsSeen, store.flashcardsRemaining]).toEqual([2, 0, 2])
    expect(store.noPrevAvailable).toBe(true)

    await store.nextFlashcard()
    expect(store.noPrevAvailable).toBe(false)
    await store.removeCurrentFlashcard()
    expect(store.noOneAvailable).toBe(true)
    expect([store.flashcardsTotal, store.flashcardsSeen]).toEqual([1, 1])
    await store.removeCurrentFlashcard()
    expect(store.flashcardsTotal).toBe(1)
  })

  it('should clear the media refs when the review runs out', async () => {
    loadFrontAudioMetadata([1])
    const store = reviewStore()
    store.loadState(new MonoStageReviewQueue([flashcard(1)]))
    await store.nextFlashcard()

    await store.nextFlashcard()

    expect(store.currFlashcard).toBeUndefined()
    expect(store.frontSideAudio).toBeUndefined()
  })

  it('should leave nothing behind when destroyed', () => {
    loadFrontAudioMetadata([1])
    const store = reviewStore()
    store.loadState(new MonoStageReviewQueue([flashcard(1)]))
    const pinia = getActivePinia()!

    store.$reset()
    destroyReviewStore(store)

    // the state entry is released, and the instance is gone too - so the next
    // useReviewStore re-runs the setup and re-captures the flashcard set
    expect(store.$id in pinia.state.value).toBe(false)
    expect(useReviewStore(ReviewSessionType.QUIZ, flashcardSetRef)).not.toBe(store)
  })

  it('should not let a revisited flashcard overwrite the one now on screen', async () => {
    // three flashcards, each with its own audio
    loadFrontAudioMetadata([1, 2, 3])
    const blobs = new Map<number, Blob>([
      [1, new Blob(['one'])],
      [2, new Blob(['two'])],
      [3, new Blob(['three'])],
    ])
    audioGet.mockImplementation((_setId, flashcardId) =>
      Promise.resolve(blobResponse(blobs.get(flashcardId)!)),
    )
    const store = reviewStore()
    store.loadState(new MonoStageReviewQueue([flashcard(1), flashcard(2), flashcard(3)]))
    await store.nextFlashcard()
    await store.nextFlashcard()
    const onScreen = store.currFlashcard!.id

    // the user steps back and forward again before the step back has settled.
    // The flashcard behind the window was dropped, so revisiting it starts a fresh
    // fetch - which the window then drops and aborts as it slides forward again.
    const back = store.prevFlashcard()
    const revisited = store.currFlashcard!.id
    await store.nextFlashcard()
    await back

    // that abandoned fetch must not write anything, or it would wipe the
    // media of the flashcard now on screen
    expect(revisited).not.toBe(onScreen)
    expect(store.currFlashcard?.id).toBe(onScreen)
    expect(store.frontSideAudio).toBe(blobs.get(onScreen))
  })

  it('should abort outstanding work on reset', async () => {
    loadFrontAudioMetadata([1, 2])
    const signals: AbortSignal[] = []
    audioGet.mockImplementation((_setId, _flashcardId, _side, signal) => {
      if (signal) signals.push(signal)
      return new Promise<AxiosResponse<Blob>>(() => {})
    })
    const store = reviewStore()
    store.loadState(new MonoStageReviewQueue([flashcard(1), flashcard(2)]))
    await vi.waitFor(() => expect(audioGet).toHaveBeenCalled())

    store.$reset()

    expect(signals.length).toBeGreaterThan(0)
    expect(signals.every((signal) => signal.aborted)).toBe(true)
  })
})
