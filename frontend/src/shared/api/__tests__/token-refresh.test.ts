import { beforeEach, describe, expect, it, vi } from 'vitest'
import axios, { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { createPinia, setActivePinia } from 'pinia'
import authClient from '@/shared/api/clients/auth-client.ts'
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
