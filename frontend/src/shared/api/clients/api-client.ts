import axios from 'axios'
import { configureDateTransformers } from '../date-transformers.ts'
import { configureTokenRefreshInterceptor } from '@/shared/api/token-refresh.ts'
import { configureRetry, DEFAULT_TIMEOUT_MS } from '@/shared/api/retry-config.ts'

const apiClient = axios.create({
  baseURL: '/api',
  withCredentials: true,
  timeout: DEFAULT_TIMEOUT_MS,
})

configureDateTransformers(apiClient)
configureTokenRefreshInterceptor(apiClient)
configureRetry(apiClient)

export default apiClient
