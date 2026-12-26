import apiClient from '@/shared/api/clients/api-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { User } from '@/shared/auth/user.ts'

export async function sendUserGetRequest() {
  Log.log(LogTag.GET, '/users/me')
  return await apiClient.get<User>('/users/me', {
    validateStatus: () => true,
  })
}

export async function sendUserTimezoneUpdateRequest(timezone: string) {
  Log.log(LogTag.PUT, `/users/me/timezone`)
  return apiClient.put<User>(`/users/me/timezone`, {
    timezone: timezone,
  })
}

export async function sendUserUpdateRequest(
  username: string,
  userEmail: string,
  languageId: number | undefined,
) {
  Log.log(LogTag.PUT, `/users`)
  return apiClient.put<User>(`/users`, {
    name: username,
    email: userEmail,
    languageId: languageId,
  })
}
