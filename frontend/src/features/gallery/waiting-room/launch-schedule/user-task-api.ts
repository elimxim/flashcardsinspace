import apiClient from '@/shared/api/clients/api-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type {
  UserTask,
  UserTaskCreateRequest,
  UserTaskLimits,
  UserTaskRun,
  UserTaskRunStatus,
  UserTaskState,
  UserTaskType,
  UserTaskUpdateRequest,
} from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'
import type { Page } from '@/shared/api/page.ts'

export async function sendUserTaskLimitsGetRequest() {
  Log.log(LogTag.GET, '/properties/tasks/limits')
  return apiClient.get<Record<UserTaskType, UserTaskLimits>>('/properties/tasks/limits')
}

export async function sendUserTasksGetRequest(setId: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks`)
  return apiClient.get<UserTask[]>(`/flashcard-sets/${setId}/tasks`)
}

export async function sendUserTaskCreateRequest(setId: number, request: UserTaskCreateRequest) {
  Log.log(LogTag.POST, `/flashcard-sets/${setId}/tasks`)
  return apiClient.post<UserTask>(`/flashcard-sets/${setId}/tasks`, request)
}

export async function sendUserTaskUpdateRequest(
  setId: number,
  id: number,
  request: UserTaskUpdateRequest,
) {
  Log.log(LogTag.PATCH, `/flashcard-sets/${setId}/tasks/${id}`)
  return apiClient.patch<UserTask>(`/flashcard-sets/${setId}/tasks/${id}`, request)
}

export async function sendUserTaskRemovalRequest(setId: number, id: number) {
  Log.log(LogTag.DELETE, `/flashcard-sets/${setId}/tasks/${id}`)
  return apiClient.delete(`/flashcard-sets/${setId}/tasks/${id}`)
}

export async function sendUserTaskStateGetRequest(setId: number, id: number) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks/${id}/state`)
  return apiClient.get<UserTaskState>(`/flashcard-sets/${setId}/tasks/${id}/state`)
}

export async function sendUserTaskLatestRunGetRequest(
  setId: number,
  type: UserTaskType,
  status: UserTaskRunStatus,
): Promise<UserTaskRun | undefined> {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks/runs/latest?type=${type}&status=${status}`)
  const response = await apiClient.get<UserTaskRun>(`/flashcard-sets/${setId}/tasks/runs/latest`, {
    params: { type, status },
  })
  return response.status === 204 ? undefined : response.data
}

export async function sendUserTaskRunsGetRequest(
  setId: number,
  id: number,
  page: number,
  size: number,
) {
  Log.log(LogTag.GET, `/flashcard-sets/${setId}/tasks/${id}/runs?page=${page}&size=${size}`)
  return apiClient.get<Page<UserTaskRun>>(`/flashcard-sets/${setId}/tasks/${id}/runs`, {
    params: { page, size },
  })
}
