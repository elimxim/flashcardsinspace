import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { type FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { flashcardSides } from '@/features/flashcards/flashcard-logic.ts'
import { sendFlashcardAudioRemovalRequest } from '@/features/flashcards/audio/audio-api.ts'
import { removeFlashcardAudioBlob } from '@/features/flashcards/audio/flashcard-audio-logic.ts'
import { useAudioStore } from '@/features/flashcards/audio/audio-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'

vi.mock(import('@/features/flashcards/audio/audio-api.ts'), async (original) => ({
  ...(await original()),
  sendFlashcardAudioRemovalRequest: vi.fn(),
}))

const removalRequest = vi.mocked(sendFlashcardAudioRemovalRequest)

const SET = { id: 1 } as FlashcardSet
const FLASHCARD = { id: 2 } as Flashcard
const AUDIO_ID = 3

describe('removeFlashcardAudioBlob', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    useAudioStore().loadState([])
    useAudioStore().setAudioId(FLASHCARD.id, flashcardSides.FRONT, AUDIO_ID)
  })

  it('should forget an audio that the server has already removed', async () => {
    removalRequest.mockRejectedValue({ response: { status: 404 } })
    const bakeError = vi.spyOn(useSpaceToaster(), 'bakeError')

    expect(await remove()).toBe(true)

    expect(useAudioStore().getAudioId(FLASHCARD.id, flashcardSides.FRONT)).toBeUndefined()
    expect(bakeError).not.toHaveBeenCalled()
  })

  it('should show an error and keep an audio that could not be removed', async () => {
    removalRequest.mockRejectedValue({ response: { status: 500 } })
    const bakeError = vi.spyOn(useSpaceToaster(), 'bakeError').mockImplementation(() => {})

    expect(await remove()).toBe(false)

    expect(useAudioStore().getAudioId(FLASHCARD.id, flashcardSides.FRONT)).toBe(AUDIO_ID)
    expect(bakeError).toHaveBeenCalledOnce()
  })
})

function remove() {
  return removeFlashcardAudioBlob(SET, FLASHCARD, AUDIO_ID, flashcardSides.FRONT)
}
