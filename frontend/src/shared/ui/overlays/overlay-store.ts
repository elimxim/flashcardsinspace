import { defineStore } from 'pinia'
import { onBeforeUnmount, watch } from 'vue'

export interface OverlayState {
  openOverlayStack: symbol[]
}

export const useOverlayStore = defineStore('overlay', {
  state: (): OverlayState => {
    return {
      openOverlayStack: [],
    }
  },
  actions: {
    add(overlay: symbol) {
      this.openOverlayStack.push(overlay)
    },
    remove(overlay: symbol) {
      this.openOverlayStack = this.openOverlayStack.filter((it) => it !== overlay)
    },
    isTopmost(overlay: symbol): boolean {
      return this.openOverlayStack[this.openOverlayStack.length - 1] === overlay
    },
    isAnyOpen(): boolean {
      return this.openOverlayStack.length > 0
    },
  },
})

export function useOpenOverlay(isOpen: () => boolean) {
  const overlayStore = useOverlayStore()
  const overlay = Symbol('overlay')

  watch(
    isOpen,
    (open) => {
      if (open) overlayStore.add(overlay)
      else overlayStore.remove(overlay)
    },
    { immediate: true },
  )

  onBeforeUnmount(() => overlayStore.remove(overlay))

  return { isTopmost: () => overlayStore.isTopmost(overlay) }
}
