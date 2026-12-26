import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { useLaunchScheduleStore } from '@/features/gallery/waiting-room/launch-schedule/launch-schedule-store.ts'
import {
  sendUserTaskLimitsGetRequest,
  sendUserTasksGetRequest,
  sendUserTaskStateGetRequest,
} from '@/features/gallery/waiting-room/launch-schedule/user-task-api.ts'
import { UserTaskType } from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'

export async function loadLaunchScheduleStore(setId: number): Promise<boolean> {
  const toaster = useSpaceToaster()
  const launchScheduleStore = useLaunchScheduleStore()

  // the schedule of another set must not show while this one loads
  if (launchScheduleStore.setId !== setId) launchScheduleStore.$reset()

  launchScheduleStore.startLoading(setId)
  // the set can be switched while the requests are on their way
  const switched = () => launchScheduleStore.setId !== setId

  try {
    const [tasks, limits] = await Promise.all([
      sendUserTasksGetRequest(setId),
      sendUserTaskLimitsGetRequest(),
    ])
    const task = tasks.data.find((it) => it.type === UserTaskType.FLASHCARDS_LAUNCH)
    const state = task ? (await sendUserTaskStateGetRequest(setId, task.id)).data : undefined
    if (switched()) return false
    launchScheduleStore.loadState(setId, task, state, limits.data.FLASHCARDS_LAUNCH)
    return true
  } catch (error) {
    Log.error(
      LogTag.STORE,
      `Failed to load launch-schedule store for FlashcardSet.id=${setId}`,
      error,
    )
    if (switched()) return false
    toaster.bakeError(userApiErrors.LAUNCH_SCHEDULE__LOADING_FAILED, errorResponseData(error))
    return false
  }
}
