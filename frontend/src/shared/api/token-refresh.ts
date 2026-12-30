import {
  AxiosError,
  type AxiosInstance,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import authClient from '@/shared/api/clients/auth-client.ts'
import type { User } from '@/shared/auth/user.ts'
import { useAuthStore } from '@/shared/auth/auth-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { loadUserSignedUpFromCookies, saveUserSignedUpToCookies } from '@/shared/auth/cookies.ts'

export function configureTokenRefreshInterceptor(axiosInstance: AxiosInstance) {
  axiosInstance.interceptors.response.use(
    (response: AxiosResponse) => response,
    async (error: AxiosError) => {
      if (!loadUserSignedUpFromCookies()) {
        return Promise.reject(error)
      } else {
        return handleUnauthorizedError(error, axiosInstance)
      }
    },
  )
}

let onSessionExpired: () => Promise<void> = async () => {}

export function setSessionExpiredHandler(handler: () => Promise<void>) {
  onSessionExpired = handler
}

interface QueuedRequest {
  resolve: (value: AxiosResponse | Promise<AxiosResponse>) => void
  reject: (error: AxiosError) => void
  config: InternalAxiosRequestConfig
}

let isRefreshing = false
let refreshPromise: Promise<boolean> | null = null
let failedQueue: QueuedRequest[] = []

function rejectQueuedRequests(error: AxiosError) {
  failedQueue.forEach(({ reject, config }) => {
    Log.log(LogTag.SYSTEM, `Reject request ${config.url}`)
    reject(error)
  })

  failedQueue = []
}

function processQueuedRequests(axiosInstance: AxiosInstance) {
  failedQueue.forEach(({ resolve, config }) => {
    Log.log(LogTag.SYSTEM, `Replay request ${config.url}`)
    resolve(axiosInstance.request(config))
  })

  failedQueue = []
}

async function sendRefreshTokenRequest() {
  Log.log(LogTag.POST, '/refresh')
  return await authClient.post<User>('/refresh')
}

/** Returns false if the login has expired, and throws if the server can't tell at the moment */
export async function attemptTokenRefresh(): Promise<boolean> {
  const authStore = useAuthStore()
  try {
    Log.log(LogTag.SYSTEM, 'Refreshing token...')
    const response = await sendRefreshTokenRequest()
    Log.log(LogTag.SYSTEM, 'Token refresh successful')
    authStore.setUser(response.data)
    saveUserSignedUpToCookies(true)
    return true
  } catch (error) {
    Log.error(LogTag.SYSTEM, 'Token refresh failed', error)
    if (error instanceof AxiosError && error.response?.status === 401) {
      authStore.resetUser()
      return false
    }
    throw error
  }
}

async function refreshToken(): Promise<boolean> {
  if (isRefreshing && refreshPromise) {
    return refreshPromise
  }

  try {
    isRefreshing = true
    refreshPromise = attemptTokenRefresh()
    return await refreshPromise
  } finally {
    isRefreshing = false
    refreshPromise = null
  }
}

async function handleUnauthorizedError(
  error: AxiosError,
  axiosInstance: AxiosInstance,
): Promise<AxiosResponse> {
  if (error.response?.status === 401) {
    Log.log(LogTag.SYSTEM, 'Handling 401 error')
    const originalRequest = error.config as InternalAxiosRequestConfig
    return new Promise<AxiosResponse>((resolve, reject) => {
      Log.log(LogTag.SYSTEM, `Request '${originalRequest.baseURL}' was queued`)
      failedQueue.push({ resolve, reject, config: originalRequest })
      if (!isRefreshing) {
        refreshToken().then(
          async (success) => {
            if (success) {
              processQueuedRequests(axiosInstance)
            } else {
              rejectQueuedRequests(error)
              await onSessionExpired()
            }
          },
          (refreshError: AxiosError) => rejectQueuedRequests(refreshError),
        )
      }
    })
  }

  return Promise.reject(error)
}
