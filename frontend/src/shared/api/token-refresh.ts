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
import { loadUserSignedUpFromCookies } from '@/shared/auth/cookies.ts'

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

export async function attemptTokenRefresh(): Promise<boolean> {
  const authStore = useAuthStore()
  try {
    Log.log(LogTag.SYSTEM, 'Refreshing token...')
    const response = await sendRefreshTokenRequest()
    Log.log(LogTag.SYSTEM, 'Token refresh successful')
    authStore.setUser(response.data)
    return true
  } catch (error) {
    authStore.resetUser()
    if (error instanceof AxiosError) {
      const axiosError = error as AxiosError
      if (axiosError.response?.status === 401 || axiosError.response?.status === 403) {
        Log.log(LogTag.SYSTEM, `Token expired: ${axiosError}`)
      }
    }
    Log.error(LogTag.SYSTEM, 'Token refresh failed', error)
    return false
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
  if (error.response?.status === 401 || error.response?.status === 403) {
    Log.log(LogTag.SYSTEM, `Handling ${error.response?.status} error`)
    const originalRequest = error.config as InternalAxiosRequestConfig
    return new Promise<AxiosResponse>((resolve, reject) => {
      Log.log(LogTag.SYSTEM, `Request '${originalRequest.baseURL}' was queued`)
      failedQueue.push({ resolve, reject, config: originalRequest })
      if (!isRefreshing) {
        refreshToken().then(async (success) => {
          if (success) {
            processQueuedRequests(axiosInstance)
          } else {
            rejectQueuedRequests(error)
            await onSessionExpired()
          }
        })
      }
    })
  }

  return Promise.reject(error)
}
