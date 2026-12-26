// @vitest-environment jsdom
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { type App, createApp, defineComponent, h, nextTick, ref } from 'vue'
import { createPinia, setActivePinia } from 'pinia'
import { useOpenOverlay, useOverlayStore } from '@/shared/ui/overlays/overlay-store.ts'

describe('open overlays', () => {
  const firstOpen = ref(false)
  const secondOpen = ref(false)
  const mounted = ref(true)
  let topmost: Record<string, () => boolean> = {}
  let app: App

  const Overlay = defineComponent({
    props: { name: { type: String, required: true }, visible: Boolean },
    setup(props) {
      topmost[props.name] = useOpenOverlay(() => props.visible).isTopmost
      return () => null
    },
  })

  beforeEach(() => {
    firstOpen.value = false
    secondOpen.value = false
    mounted.value = true
    topmost = {}
    const pinia = createPinia()
    setActivePinia(pinia)
    app = createApp(() =>
      mounted.value
        ? [
            h(Overlay, { name: 'first', visible: firstOpen.value }),
            h(Overlay, { name: 'second', visible: secondOpen.value }),
          ]
        : null,
    )
    app.use(pinia).mount(document.createElement('div'))
  })

  afterEach(() => app.unmount())

  it('should know whether anything is open', async () => {
    expect(useOverlayStore().isAnyOpen()).toBe(false)

    firstOpen.value = true
    await nextTick()
    expect(useOverlayStore().isAnyOpen()).toBe(true)

    firstOpen.value = false
    await nextTick()
    expect(useOverlayStore().isAnyOpen()).toBe(false)
  })

  it('should treat the one opened last as the topmost', async () => {
    secondOpen.value = true
    await nextTick()
    firstOpen.value = true
    await nextTick()
    expect([topmost.first(), topmost.second()]).toEqual([true, false])

    firstOpen.value = false
    await nextTick()
    expect(topmost.second()).toBe(true)
  })

  it('should forget an overlay removed from the page while open', async () => {
    firstOpen.value = true
    await nextTick()

    mounted.value = false
    await nextTick()

    expect(useOverlayStore().isAnyOpen()).toBe(false)
  })
})
