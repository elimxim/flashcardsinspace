import { describe, expect, it } from 'vitest'
import { AxiosError, AxiosHeaders } from 'axios'
import { isRetryableRequestError } from '@/shared/api/retry-config.ts'

function requestError(method: string, code: string | undefined, status?: number): AxiosError {
  const config = { method: method, headers: new AxiosHeaders() }
  const response = status
    ? { data: {}, status: status, statusText: '', headers: {}, config: config }
    : undefined
  return new AxiosError('failed', code, config, undefined, response)
}

describe('isRetryableRequestError', () => {
  it.each(['get', 'put', 'patch', 'delete'])('should retry a timed-out %s', (method) => {
    expect(isRetryableRequestError(requestError(method, 'ECONNABORTED'))).toBe(true)
    expect(isRetryableRequestError(requestError(method, 'ETIMEDOUT'))).toBe(true)
  })

  it('should not retry a timed-out post, the server may have run it', () => {
    expect(isRetryableRequestError(requestError('post', 'ECONNABORTED'))).toBe(false)
  })

  it.each(['get', 'put', 'patch', 'delete'])('should retry a %s after a server error', (method) => {
    expect(isRetryableRequestError(requestError(method, 'ERR_BAD_RESPONSE', 503))).toBe(true)
    expect(isRetryableRequestError(requestError(method, 'ERR_BAD_REQUEST', 429))).toBe(true)
  })

  it.each(['get', 'put', 'patch', 'delete'])('should not retry a refused %s', (method) => {
    for (const status of [400, 401, 403, 404, 409]) {
      expect(isRetryableRequestError(requestError(method, 'ERR_BAD_REQUEST', status))).toBe(false)
    }
  })

  it('should retry a post only when it did not reach the server', () => {
    expect(isRetryableRequestError(requestError('post', 'ERR_NETWORK'))).toBe(true)
    expect(isRetryableRequestError(requestError('post', 'ERR_BAD_RESPONSE', 503))).toBe(false)
  })
})
