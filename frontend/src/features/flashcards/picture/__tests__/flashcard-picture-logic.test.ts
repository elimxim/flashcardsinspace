import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { type Flashcard } from '@/features/flashcards/flashcard-model.ts'
import { type FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'
import { flashcardSides } from '@/features/flashcards/flashcard-logic.ts'
import { sendFlashcardPictureRemovalRequest } from '@/features/flashcards/picture/picture-api.ts'
import { removeFlashcardPictureBlob } from '@/features/flashcards/picture/flashcard-picture-logic.ts'
import { usePictureStore } from '@/features/flashcards/picture/picture-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'

vi.mock(import('@/features/flashcards/picture/picture-api.ts'), async (original) => ({
  ...(await original()),
  sendFlashcardPictureRemovalRequest: vi.fn(),
}))

const removalRequest = vi.mocked(sendFlashcardPictureRemovalRequest)

const SET = { id: 1 } as FlashcardSet
const FLASHCARD = { id: 2 } as Flashcard
const PICTURE_ID = 3

describe('removeFlashcardPictureBlob', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    usePictureStore().loadState([])
    usePictureStore().setPicture(FLASHCARD.id, flashcardSides.FRONT, {
      id: PICTURE_ID,
      width: 400,
      height: 300,
    })
  })

  it('should forget a picture that the server has already removed', async () => {
    removalRequest.mockRejectedValue({ response: { status: 404 } })
    const bakeError = vi.spyOn(useSpaceToaster(), 'bakeError')

    expect(await remove()).toBe(true)

    expect(usePictureStore().getPictureId(FLASHCARD.id, flashcardSides.FRONT)).toBeUndefined()
    expect(bakeError).not.toHaveBeenCalled()
  })

  it('should show an error and keep a picture that could not be removed', async () => {
    removalRequest.mockRejectedValue({ response: { status: 500 } })
    const bakeError = vi.spyOn(useSpaceToaster(), 'bakeError').mockImplementation(() => {})

    expect(await remove()).toBe(false)

    expect(usePictureStore().getPictureId(FLASHCARD.id, flashcardSides.FRONT)).toBe(PICTURE_ID)
    expect(bakeError).toHaveBeenCalledOnce()
  })
})

function remove() {
  return removeFlashcardPictureBlob(SET, FLASHCARD, PICTURE_ID, flashcardSides.FRONT)
}
