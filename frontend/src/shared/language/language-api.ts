import publicApiClient from '@/shared/api/clients/public-api-client.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import type { Language } from '@/shared/language/language.ts'

export async function sendLanguagesGetRequest() {
  Log.log(LogTag.GET, '/languages')
  return await publicApiClient.get<Language[]>('/languages')
}
