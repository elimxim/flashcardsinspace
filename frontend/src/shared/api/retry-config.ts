import { AxiosError, AxiosInstance } from 'axios'
import axiosRetry, { exponentialDelay, isNetworkError, isRetryableError } from 'axios-retry'
import { Log, LogTag } from '@/shared/logger/logger.ts'

export const DEFAULT_TIMEOUT_MS = 4_000
export const LONG_TIMEOUT_MS = 30_000

const MAX_RETRIES = 3
const BASE_DELAY_MS = 300

const IDEMPOTENT_METHODS = new Set(['get', 'head', 'options', 'put', 'patch', 'delete'])
const TIMEOUT_CODES = new Set(['ECONNABORTED', 'ETIMEDOUT'])

/**
 * Configure transient-failure retries on an axios instance.
 *
 * Retries network errors, and the timeouts, 429 and 5xx of idempotent requests. Never 401,
 * which belongs to token-refresh.ts, or 403.
 */
export function configureRetry(axiosInstance: AxiosInstance) {
  axiosRetry(axiosInstance, {
    retries: MAX_RETRIES,
    shouldResetTimeout: true,
    retryCondition: isRetryableRequestError,
    retryDelay: (retryCount, error) => exponentialDelay(retryCount, error, BASE_DELAY_MS),
    onRetry: (retryCount, error, config) => {
      Log.log(
        LogTag.API,
        `Retry ${retryCount}/${MAX_RETRIES} for ${config.method?.toUpperCase()} ${config.url} (${describeError(error)})`,
      )
    },
  })
}

export function isRetryableRequestError(error: AxiosError): boolean {
  return isNetworkError(error) || (isIdempotent(error) && (isRetryableError(error) || isTimeout(error)))
}

function isIdempotent(error: AxiosError): boolean {
  const method = error.config?.method?.toLowerCase()
  return method !== undefined && IDEMPOTENT_METHODS.has(method)
}

function isTimeout(error: AxiosError): boolean {
  return !error.response && error.code !== undefined && TIMEOUT_CODES.has(error.code)
}

function describeError(error: AxiosError): string {
  if (error.response) return `status ${error.response.status}`
  return error.code ?? 'network error'
}
