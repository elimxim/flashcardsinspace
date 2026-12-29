import { type APIRequestContext, test as base, expect } from '@playwright/test'
import { logIn } from './account.ts'

export { expect }

type StorageState = Awaited<ReturnType<APIRequestContext['storageState']>>

/** For the specs that sign up or log in themselves. Fails a test on an unexpected error in the app. */
export const visitorTest = base.extend<{ allowedErrors: string[]; noErrors: void }>({
  // the app asks who is logged in, and gets a 401 for a visitor
  allowedErrors: [['status of 401'], { option: true }],
  noErrors: [
    async ({ page, allowedErrors }, use) => {
      const errors: string[] = []
      page.on('pageerror', (error) => errors.push(`Uncaught: ${error.message}`))
      page.on('console', (message) => {
        if (message.type() === 'error') errors.push(message.text())
      })
      page.on('response', (response) => {
        if (response.status() >= 500) errors.push(`${response.status()} ${response.url()}`)
      })
      await use()
      const unexpected = errors.filter((error) => !allowedErrors.some((it) => error.includes(it)))
      expect(unexpected, 'errors in the app').toEqual([])
    },
    { auto: true },
  ],
})

/** Starts logged in as the well-known user of this worker, who has no flashcard sets yet. */
export const test = visitorTest.extend<{ api: APIRequestContext }, { session: StorageState }>({
  session: [
    async ({ playwright }, use, { parallelIndex, project }) => {
      const request = await playwright.request.newContext({ baseURL: project.use.baseURL })
      await logIn(request, `stacy-${parallelIndex}@test.com`)
      await use(await request.storageState())
      await request.dispose()
    },
    { scope: 'worker' },
  ],
  storageState: ({ session }, use) => use(session),
  allowedErrors: [],
  api: [
    async ({ playwright, session, baseURL }, use) => {
      const request = await playwright.request.newContext({ baseURL, storageState: session })
      const response = await request.get('/api/flashcard-sets')
      await expect(response).toBeOK()
      for (const { id } of (await response.json()) as { id: number }[]) {
        await expect(await request.delete(`/api/flashcard-sets/${id}`)).toBeOK()
      }
      await use(request)
      await request.dispose()
    },
    { auto: true },
  ],
})
