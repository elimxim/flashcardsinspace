import axios from 'axios'
import { configureRetry, DEFAULT_TIMEOUT_MS } from '@/shared/api/retry-config.ts'

const publicApiClient = axios.create({
  baseURL: '/api-public',
  withCredentials: false,
  timeout: DEFAULT_TIMEOUT_MS,
})

configureRetry(publicApiClient)

export default publicApiClient
