// @vitest-environment jsdom
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { type App, createApp, defineComponent, h, nextTick, reactive, ref } from 'vue'
import { useLaunchedFlashcardsWatch } from '@/features/gallery/waiting-room/launch-schedule/launched-flashcards-check.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { useOpenOverlay } from '@/shared/ui/overlays/overlay-store.ts'
import { sendUserTaskLatestRunGetRequest } from '@/features/gallery/waiting-room/launch-schedule/user-task-api.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

const { route } = vi.hoisted(() => ({
  route: { current: { name: '', meta: { requiresAuth: true } } },
}))

vi.mock(import('vue-router'), () => ({ useRoute: () => route.current }) as never)
vi.mock(
  import('@/router/route-names.ts'),
  () => ({ routeNames: { controlPanel: 'controlPanel', review: 'review' } }) as never,
)
vi.mock(import('@/features/gallery/waiting-room/launch-schedule/user-task-api.ts'), () => ({
  sendUserTaskLatestRunGetRequest: vi.fn(),
}))

const CHECK_MS = 30_000
const SET_ID = 1
const OTHER_SET_ID = 2

const settingsOpen = ref(false)
const uploadOpen = ref(false)

// each modal is a component of its own, as in the app
const modals = [settingsOpen, uploadOpen].map((open) =>
  defineComponent(() => {
    useOpenOverlay(() => open.value)
    return () => null
  }),
)

function loadSet(id: number) {
  useFlashcardStore().loadState({ id } as FlashcardSet, [])
  return nextTick()
}

async function checkFinds(runId: number | null) {
  vi.mocked(sendUserTaskLatestRunGetRequest).mockResolvedValue(
    (runId === null ? undefined : { id: runId }) as never,
  )
  await vi.advanceTimersByTimeAsync(CHECK_MS)
}

describe('checking for launched flashcards', () => {
  let app: App

  beforeEach(async () => {
    vi.useFakeTimers()
    settingsOpen.value = false
    uploadOpen.value = false
    vi.spyOn(document, 'hasFocus').mockReturnValue(true)
    route.current = reactive({ name: 'controlPanel', meta: { requiresAuth: true } })
    const pinia = createPinia()
    setActivePinia(pinia)
    app = createApp({
      setup() {
        useLaunchedFlashcardsWatch()
        return () => modals.map((modal) => h(modal))
      },
    })
    app.use(pinia).mount(document.createElement('div'))
    await loadSet(SET_ID)
  })

  afterEach(() => {
    app.unmount()
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('should offer a reload only for a launch newer than the loaded data', async () => {
    await checkFinds(5)
    expect(useGalleryToggleStore().liftoffOpen).toBe(false)

    await checkFinds(6)
    expect(useGalleryToggleStore().liftoffOpen).toBe(true)
  })

  it('should offer a reload for the first launch ever', async () => {
    await checkFinds(null)
    await checkFinds(1)

    expect(useGalleryToggleStore().liftoffOpen).toBe(true)
  })

  it('should ask again only for a later launch', async () => {
    const toggleStore = useGalleryToggleStore()
    await checkFinds(5)
    await checkFinds(6)
    toggleStore.liftoffOpen = false

    await checkFinds(6)
    expect(toggleStore.liftoffOpen).toBe(false)

    await checkFinds(7)
    expect(toggleStore.liftoffOpen).toBe(true)
  })

  it('should wait for the review to end', async () => {
    route.current.name = 'review'
    await checkFinds(5)
    await checkFinds(6)
    expect(useGalleryToggleStore().liftoffOpen).toBe(false)

    route.current.name = 'controlPanel'
    await nextTick()
    expect(useGalleryToggleStore().liftoffOpen).toBe(true)
  })

  it('should wait for the open modal to close', async () => {
    settingsOpen.value = true
    await checkFinds(5)
    await checkFinds(6)
    expect(useGalleryToggleStore().liftoffOpen).toBe(false)

    settingsOpen.value = false
    await nextTick()
    expect(useGalleryToggleStore().liftoffOpen).toBe(true)
  })

  it('should keep waiting when one modal is replaced by another', async () => {
    settingsOpen.value = true
    await checkFinds(5)
    await checkFinds(6)

    settingsOpen.value = false
    uploadOpen.value = true
    await nextTick()

    expect(useGalleryToggleStore().liftoffOpen).toBe(false)
  })

  it('should start over once another set is loaded', async () => {
    await checkFinds(5)
    await loadSet(OTHER_SET_ID)

    await checkFinds(20)

    expect(useGalleryToggleStore().liftoffOpen).toBe(false)
  })

  it('should start over once the same set is reloaded', async () => {
    await checkFinds(5)
    useFlashcardStore().$reset()
    await nextTick()
    await loadSet(SET_ID)

    await checkFinds(6)

    expect(useGalleryToggleStore().liftoffOpen).toBe(false)
  })

  it('should ignore an answer for a set that was switched away', async () => {
    await checkFinds(5)
    let answer = () => {}
    vi.mocked(sendUserTaskLatestRunGetRequest).mockImplementationOnce(
      () => new Promise((resolve) => (answer = () => resolve({ id: 6 } as never))),
    )
    await vi.advanceTimersByTimeAsync(CHECK_MS)
    await loadSet(OTHER_SET_ID)

    answer()
    await checkFinds(20)

    expect(useGalleryToggleStore().liftoffOpen).toBe(false)
  })
})
