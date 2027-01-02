import type { Locator, Page } from '@playwright/test'
import { type PictureFile, pictureFile } from './pictures.ts'
import { expect } from './test.ts'
import { button, input } from './ui.ts'

export type Side = 'Front side' | 'Back side'

export async function fillSides(modal: Locator, front: string, back: string) {
  await input(modal, 'Front side').fill(front)
  await input(modal, 'Back side').fill(back)
}

export function sideGroup(modal: Locator, side: Side) {
  return modal.getByRole('group', { name: side })
}

/** Saves the edited flashcard */
export async function save(modal: Locator) {
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
}

/** Chooses a picture, a red one if it's not given, and waits until it is processed */
export async function choosePicture(page: Page, modal: Locator, side: Side, picture?: PictureFile) {
  await chooseFile(page, modal, side, picture ?? (await pictureFile(page, 'red')))
  await expect(button(sideGroup(modal, side), 'View the picture')).toBeEnabled()
}

export async function chooseFile(page: Page, modal: Locator, side: Side, file: PictureFile) {
  await openPictureOptions(modal, side)
  const chooser = page.waitForEvent('filechooser')
  await button(sideGroup(modal, side), 'Choose a picture').click()
  await (await chooser).setFiles(file)
}

export async function removePicture(modal: Locator, side: Side) {
  await openPictureOptions(modal, side)
  await button(sideGroup(modal, side), 'Remove the picture').click()
}

/** They stay open after a picture is chosen */
async function openPictureOptions(modal: Locator, side: Side) {
  const group = sideGroup(modal, side)
  if (await button(group, 'Choose a picture').isVisible()) return
  await button(group, 'Picture options').click()
}

/** The server refuses the next request of this kind: for a picture or a voice, the one of `side` */
export async function refuseOnce(
  page: Page,
  path: 'picture' | 'audio' | 'publish',
  side?: 'FRONT' | 'BACK',
) {
  let refused = false
  await page.route(new RegExp(`/flashcards/\\d+/${path}$`), async (route) => {
    const body = route.request().postDataBuffer()
    if (refused || (side && !body?.includes(side))) return route.fallback()
    refused = true
    await route.fulfill({ status: 400, json: {} })
  })
}

/** The pictures or voices are loaded, or refused, only when the returned function is called */
export async function holdLoading(page: Page, path: 'picture' | 'audio', { refuse = false } = {}) {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  const loading: Promise<void>[] = []
  await page.route(`**/${path}?side=*`, (route) => {
    const load = async () => {
      const response = await route.fetch()
      await connected
      await route.fulfill(refuse ? { status: 400, json: {} } : { response })
    }
    // a file that isn't needed any more can't be delivered
    loading.push(load().catch(() => {}))
  })
  return async () => {
    connect()
    await Promise.all(loading)
  }
}
