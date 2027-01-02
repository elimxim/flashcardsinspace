import { defineStore } from 'pinia'
import type {
  FlashcardPicture,
  FlashcardPictureMetadata,
} from '@/features/flashcards/flashcard-model.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { flashcardSides } from '@/features/flashcards/flashcard-logic.ts'

type PictureInfo = Pick<FlashcardPicture, 'id' | 'width' | 'height'>

export interface PictureState {
  pictureMap: Map<string, PictureInfo>
  loaded: boolean
}

export const usePictureStore = defineStore('picture', {
  state: (): PictureState => {
    return {
      pictureMap: new Map(),
      loaded: false,
    }
  },
  actions: {
    loadState(pictureMetadata: FlashcardPictureMetadata[]) {
      Log.log(LogTag.STORE, `picture.loadState: ${pictureMetadata.length} metadata size`)
      this.$reset()
      this.pictureMap = new Map(
        pictureMetadata.map(({ flashcardId, flashcardSide, pictureId, width, height }) => [
          pictureMapKey(flashcardId, flashcardSide),
          { id: pictureId, width, height },
        ]),
      )
      this.loaded = true
    },
    checkStateLoaded() {
      if (!this.loaded) throw Error(`picture.checkStateLoaded: !loaded`)
    },
    setPicture(flashcardId: number, side: string, { id, width, height }: PictureInfo) {
      Log.log(
        LogTag.STORE,
        `picture.setPicture: Picture.id=${id}, Flashcard.id=${flashcardId}, Flashcard.side=${side}`,
      )
      this.checkStateLoaded()
      const key = pictureMapKey(flashcardId, side)
      this.pictureMap.set(key, { id, width, height })
    },
    getPictureId(flashcardId: number | undefined, side: string): number | undefined {
      if (!flashcardId) return undefined
      this.checkStateLoaded()
      return this.pictureMap.get(pictureMapKey(flashcardId, side))?.id
    },
    getPictureRatio(flashcardId: number, side: string): number | undefined {
      this.checkStateLoaded()
      const picture = this.pictureMap.get(pictureMapKey(flashcardId, side))
      return picture && picture.width / picture.height
    },
    hasPicture(flashcardId: number): boolean {
      return Object.values(flashcardSides).some((side) =>
        this.pictureMap.has(pictureMapKey(flashcardId, side)),
      )
    },
    removePictureId(flashcardId: number, side: string) {
      Log.log(
        LogTag.STORE,
        `picture.removePictureId: Flashcard.id=${flashcardId}, Flashcard.side=${side}`,
      )
      this.checkStateLoaded()
      const key = pictureMapKey(flashcardId, side)
      this.pictureMap.delete(key)
    },
  },
})

const pictureMapKey: (flashcardId: number, side: string) => string = (flashcardId, side) =>
  `${flashcardId}-${side}`
