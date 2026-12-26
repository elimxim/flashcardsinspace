import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useLaunchScheduleStore } from '@/features/gallery/waiting-room/launch-schedule/launch-schedule-store.ts'
import { UserTaskType } from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'
import {
  sendUserTaskLimitsGetRequest,
  sendUserTasksGetRequest,
  sendUserTaskStateGetRequest,
} from '@/features/gallery/waiting-room/launch-schedule/user-task-api.ts'
import { loadLaunchScheduleStore } from '@/features/gallery/waiting-room/launch-schedule/launch-schedule-loading.ts'

const { bakeError } = vi.hoisted(() => ({ bakeError: vi.fn() }))

vi.mock(import('@/features/gallery/waiting-room/launch-schedule/user-task-api.ts'), () => ({
  sendUserTaskLimitsGetRequest: vi.fn(),
  sendUserTasksGetRequest: vi.fn(),
  sendUserTaskStateGetRequest: vi.fn(),
}))
vi.mock(
  import('@/shared/ui/toasts/toast-store.ts'),
  () => ({ useSpaceToaster: () => ({ bakeError }) }) as never,
)

const OLD_SET = 1
const NEW_SET = 2

const limits = { maxPerDay: 1, scheduleStepMinutes: 10, minScheduleGapMinutes: 60 }

function tasksOf(setId: number) {
  return { data: [{ id: setId * 10, type: UserTaskType.FLASHCARDS_LAUNCH }] } as never
}

describe('loading the launch schedule', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    vi.mocked(sendUserTasksGetRequest).mockImplementation(async (setId) => tasksOf(setId))
    vi.mocked(sendUserTaskLimitsGetRequest).mockResolvedValue({
      data: { [UserTaskType.FLASHCARDS_LAUNCH]: limits },
    } as never)
    vi.mocked(sendUserTaskStateGetRequest).mockResolvedValue({
      data: { failedAttempts: 0 },
    } as never)
  })

  it('should load the schedule of the set', async () => {
    const store = useLaunchScheduleStore()

    expect(await loadLaunchScheduleStore(OLD_SET)).toBe(true)

    expect(store.loaded).toBe(true)
    expect(store.setId).toBe(OLD_SET)
    expect(store.task?.id).toBe(10)
  })

  it('should drop the schedule once another set starts loading', async () => {
    const store = useLaunchScheduleStore()
    await loadLaunchScheduleStore(OLD_SET)

    const loading = loadLaunchScheduleStore(NEW_SET)

    expect(store.loaded).toBe(false)
    expect(store.task).toBeUndefined()
    await loading
  })

  it('should not show the previous schedule when the new one fails to load', async () => {
    const store = useLaunchScheduleStore()
    await loadLaunchScheduleStore(OLD_SET)
    vi.mocked(sendUserTasksGetRequest).mockRejectedValue(new Error('offline'))

    expect(await loadLaunchScheduleStore(NEW_SET)).toBe(false)

    expect(store.loaded).toBe(false)
    expect(store.task).toBeUndefined()
  })

  it('should ignore a response that arrives after the set was switched', async () => {
    const store = useLaunchScheduleStore()
    let answerOld = () => {}
    vi.mocked(sendUserTasksGetRequest).mockImplementationOnce(
      () => new Promise((resolve) => (answerOld = () => resolve(tasksOf(OLD_SET)))),
    )
    const oldLoading = loadLaunchScheduleStore(OLD_SET)
    await loadLaunchScheduleStore(NEW_SET)

    answerOld()

    expect(await oldLoading).toBe(false)
    expect(store.setId).toBe(NEW_SET)
    expect(store.task?.id).toBe(20)
  })

  it('should not report a failure for a set that was switched away', async () => {
    let failOld = () => {}
    vi.mocked(sendUserTasksGetRequest).mockImplementationOnce(
      () => new Promise((_, reject) => (failOld = () => reject(new Error('offline')))),
    )
    const oldLoading = loadLaunchScheduleStore(OLD_SET)
    await loadLaunchScheduleStore(NEW_SET)

    failOld()

    expect(await oldLoading).toBe(false)
    expect(bakeError).not.toHaveBeenCalled()
  })
})
