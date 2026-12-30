import { beforeEach, describe, expect, it, vi } from 'vitest'
import axios, { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { createPinia, setActivePinia } from 'pinia'
import authClient from '@/shared/api/clients/auth-client.ts'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import type { User } from '@/shared/auth/user.ts'
import {
  configureTokenRefreshInterceptor,
  setSessionExpiredHandler,
} from '@/shared/api/token-refresh.ts'

vi.mock('@/shared/auth/cookies.ts', () => ({
  loadUserSignedUpFromCookies: () => true,
  saveUserSignedUpToCookies: () => {},
}))

/** Answers with the given statuses, one per request; the last one repeats */
function serverAnswering(...statuses: number[]) {
  return vi.fn(async (config: InternalAxiosRequestConfig): Promise<AxiosResponse> => {
    const status = statuses.length > 1 ? statuses.shift()! : statuses[0]!
    const response = { data: {}, status, statusText: '', headers: {}, config }
    if (status < 400) return response
    throw new AxiosError('failed', AxiosError.ERR_BAD_REQUEST, config, undefined, response)
  })
}

function clientOf(api: ReturnType<typeof serverAnswering>) {
  const client = axios.create({ adapter: api })
  configureTokenRefreshInterceptor(client)
  return client
}

describe('token refresh', () => {
  const onSessionExpired = vi.fn(async () => {})

  beforeEach(() => {
    setActivePinia(createPinia())
    onSessionExpired.mockClear()
    setSessionExpiredHandler(onSessionExpired)
  })

  it('should refresh the token and replay the request on 401', async () => {
    const api = serverAnswering(401, 200)
    const refresh = serverAnswering(200)
    authClient.defaults.adapter = refresh

    const response = await clientOf(api).get('/flashcard-sets')

    expect(response.status).toBe(200)
    expect(refresh).toHaveBeenCalledTimes(1)
    expect(api).toHaveBeenCalledTimes(2)
  })

  it('should pass a 403 to the caller without a refresh', async () => {
    // a replay would succeed, so a refresh on 403 fails the test instead of looping
    const api = serverAnswering(403, 200)
    const refresh = serverAnswering(200)
    authClient.defaults.adapter = refresh

    await expect(clientOf(api).get('/flashcard-sets/1')).rejects.toMatchObject({
      response: { status: 403 },
    })

    expect(refresh).not.toHaveBeenCalled()
    expect(api).toHaveBeenCalledTimes(1)
  })

  it('should refresh the token once for requests that fail together', async () => {
    const api = serverAnswering(401, 401, 200)
    const refresh = serverAnswering(200)
    authClient.defaults.adapter = refresh
    const client = clientOf(api)

    const responses = await Promise.all([client.get('/flashcard-sets'), client.get('/languages')])

    expect(responses.map(({ status }) => status)).toEqual([200, 200])
    expect(refresh).toHaveBeenCalledTimes(1)
  })

  it('should keep the session when the server can not refresh the token at the moment', async () => {
    const user = { id: 1 } as User
    useAuthStore().setUser(user)
    const api = serverAnswering(401)
    authClient.defaults.adapter = serverAnswering(503)

    await expect(clientOf(api).get('/flashcard-sets')).rejects.toMatchObject({
      response: { status: 503 },
    })

    expect(onSessionExpired).not.toHaveBeenCalled()
    expect(useAuthStore().user).toEqual(user)
  })

  it('should end the session when the refresh is refused too', async () => {
    const api = serverAnswering(401)
    authClient.defaults.adapter = serverAnswering(401)

    await expect(clientOf(api).get('/flashcard-sets')).rejects.toMatchObject({
      response: { status: 401 },
    })

    await vi.waitFor(() => expect(onSessionExpired).toHaveBeenCalledTimes(1))
    expect(api).toHaveBeenCalledTimes(1)
  })
})
