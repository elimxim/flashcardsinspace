import axios from 'axios'
import { configureDateTransformers } from '../date-transformers.ts'
import { configureRetry, DEFAULT_TIMEOUT_MS } from '@/shared/api/retry-config.ts'

const authClient = axios.create({
  baseURL: '/auth',
  withCredentials: true,
  timeout: DEFAULT_TIMEOUT_MS,
})

configureDateTransformers(authClient)
configureRetry(authClient)

export default authClient
