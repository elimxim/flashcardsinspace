import { AxiosError, AxiosInstance } from 'axios'
import axiosRetry, { exponentialDelay, isNetworkOrIdempotentRequestError } from 'axios-retry'
import { Log, LogTag } from '@/shared/logger/logger.ts'

export const DEFAULT_TIMEOUT_MS = 4_000
export const LONG_TIMEOUT_MS = 30_000

const MAX_RETRIES = 3
const BASE_DELAY_MS = 300

const IDEMPOTENT_METHODS = new Set(['get', 'head', 'options', 'put', 'delete'])
const TIMEOUT_CODES = new Set(['ECONNABORTED', 'ETIMEDOUT'])

/**
 * Configure transient-failure retries on an axios instance.
 *
 * Uses axios-retry's default condition (network errors + idempotent 4xx/5xx),
 * which never retries 401 — it belongs to token-refresh.ts — or 403, plus timeouts of
 * idempotent requests, which it leaves out.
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
  return isNetworkOrIdempotentRequestError(error) || isIdempotentTimeout(error)
}

function isIdempotentTimeout(error: AxiosError): boolean {
  if (error.response || !error.code || !TIMEOUT_CODES.has(error.code)) return false
  const method = error.config?.method?.toLowerCase()
  return method !== undefined && IDEMPOTENT_METHODS.has(method)
}

function describeError(error: AxiosError): string {
  if (error.response) return `status ${error.response.status}`
  return error.code ?? 'network error'
}
