// @vitest-environment jsdom
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { type App, createApp, nextTick, reactive } from 'vue'
import { useLaunchedFlashcardsWatch } from '@/features/gallery/waiting-room/launch-schedule/launched-flashcards-check.ts'
import { useFlashcardStore } from '@/features/flashcards/flashcard-store.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { sendUserTaskLatestRunGetRequest } from '@/api/api-client.ts'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

const { route } = vi.hoisted(() => ({
  route: { current: { name: '', meta: { requiresAuth: true } } },
}))

vi.mock(import('vue-router'), () => ({ useRoute: () => route.current }) as never)
vi.mock(
  import('@/router'),
  () => ({ routeNames: { controlPanel: 'controlPanel', review: 'review' } }) as never,
)
vi.mock(import('@/api/api-client.ts'), () => ({ sendUserTaskLatestRunGetRequest: vi.fn() }))

const CHECK_MS = 30_000
const SET_ID = 1
const OTHER_SET_ID = 2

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
    vi.spyOn(document, 'hasFocus').mockReturnValue(true)
    route.current = reactive({ name: 'controlPanel', meta: { requiresAuth: true } })
    const pinia = createPinia()
    setActivePinia(pinia)
    app = createApp({
      setup() {
        useLaunchedFlashcardsWatch()
        return () => null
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
    expect(useToggleStore().liftoffOpen).toBe(false)

    await checkFinds(6)
    expect(useToggleStore().liftoffOpen).toBe(true)
  })

  it('should offer a reload for the first launch ever', async () => {
    await checkFinds(null)
    await checkFinds(1)

    expect(useToggleStore().liftoffOpen).toBe(true)
  })

  it('should ask again only for a later launch', async () => {
    const toggleStore = useToggleStore()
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
    expect(useToggleStore().liftoffOpen).toBe(false)

    route.current.name = 'controlPanel'
    await nextTick()
    expect(useToggleStore().liftoffOpen).toBe(true)
  })

  it('should start over once another set is loaded', async () => {
    await checkFinds(5)
    await loadSet(OTHER_SET_ID)

    await checkFinds(20)

    expect(useToggleStore().liftoffOpen).toBe(false)
  })

  it('should start over once the same set is reloaded', async () => {
    await checkFinds(5)
    useFlashcardStore().$reset()
    await nextTick()
    await loadSet(SET_ID)

    await checkFinds(6)

    expect(useToggleStore().liftoffOpen).toBe(false)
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

    expect(useToggleStore().liftoffOpen).toBe(false)
  })
})
