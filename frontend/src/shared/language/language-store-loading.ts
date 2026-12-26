import { useLanguageStore } from '@/shared/language/language-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { sendLanguagesGetRequest } from '@/shared/language/language-api.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'

export async function loadLanguageStore(): Promise<boolean> {
  const languageStore = useLanguageStore()
  const toaster = useSpaceToaster()

  if (languageStore.loaded) {
    Log.log(LogTag.STORE, 'language store is already loaded')
    return true
  }

  return await sendLanguagesGetRequest()
    .then((response) => {
      languageStore.loadState(response.data)
      return true
    })
    .catch((error) => {
      Log.error(LogTag.STORE, 'Failed to load language store', error)
      toaster.bakeError(userApiErrors.DATA_LOADING, error.response?.data)
      return false
    })
}
