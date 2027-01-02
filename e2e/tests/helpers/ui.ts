import { expect, type Locator, type Page } from '@playwright/test'

export function input(parent: Page | Locator, name: string) {
  return parent.getByRole('textbox', { name, exact: true })
}

export function button(parent: Page | Locator, name: string) {
  return parent.getByRole('button', { name, exact: true })
}

/** The switch itself is invisible, so click what is drawn around it: `toggle(…).locator('..')` */
export function toggle(parent: Page | Locator, name: string | RegExp) {
  return parent.getByRole('switch', { name })
}

export function dialog(page: Page, title: string) {
  return page.getByRole('dialog', { name: title, exact: true })
}

export function menuItem(page: Page, name: string) {
  return page.getByRole('navigation').getByRole('button', { name, exact: true })
}

export async function openFromMenu(page: Page, name: string) {
  await menuItem(page, name).click()
}

/** An invalid field gets an exclamation mark */
export function marked(page: Page, field: string) {
  return page.getByText(`${field}!`, { exact: true })
}

export async function pickLanguage(parent: Page | Locator, language = 'English') {
  await input(parent, 'Language').click()
  await parent.getByText(language, { exact: true }).click()
}

/** Without connection the app tries for some seconds before it shows the error, so it needs a longer timeout */
export async function expectToast(page: Page, title: string, { timeout = 5_000 } = {}) {
  await expect(toast(page, title)).toBeVisible({ timeout })
}

/** When the same toast comes again, the old one is still leaving below it */
export function toast(page: Page, title: string) {
  return page.getByRole('alert').filter({ hasText: title }).first()
}

/** Collects the requests that the page sends to `path` from now on: all, or only those of one method */
export function sentTo(page: Page, path: string, method?: string) {
  const urls: string[] = []
  page.on('request', (request) => {
    if (method && request.method() !== method) return
    if (request.url().endsWith(path)) urls.push(request.url())
  })
  return urls
}

/** Slides the thumb of a "Slide to …" with the mouse: to the end, or only a part of the way */
export async function slide(page: Page, name: string, part = 1) {
  const thumb = page.getByRole('slider', { name, exact: true })
  const from = await middleOf(thumb)
  const track = (await thumb.locator('..').boundingBox())!
  await page.mouse.move(from.x, from.y)
  await page.mouse.down()
  await page.mouse.move(from.x + track.width * part, from.y, { steps: 5 })
  await page.mouse.up()
}

type Point = { x: number; y: number }

/** A finger that can be held and moved. Playwright can only tap, and its mouse isn't held by what it drags. */
export async function newFinger(page: Page) {
  const session = await page.context().newCDPSession(page)
  const send = (type: 'touchStart' | 'touchMove' | 'touchEnd', touchPoints: Point[]) =>
    session.send('Input.dispatchTouchEvent', { type, touchPoints })
  return {
    down: (point: Point) => send('touchStart', [point]),
    move: (point: Point) => send('touchMove', [point]),
    up: () => send('touchEnd', []),
  }
}

export async function swipe(page: Page, from: Point, to: Point) {
  const STEPS = 10
  const finger = await newFinger(page)
  await finger.down(from)
  for (let step = 1; step <= STEPS; step++) {
    const part = step / STEPS
    await finger.move({ x: from.x + (to.x - from.x) * part, y: from.y + (to.y - from.y) * part })
  }
  await finger.up()
}

/** The middle of a button, for a finger */
export async function middleOf(locator: Locator): Promise<Point> {
  // clicks nothing, only waits until it has stopped moving
  await locator.click({ trial: true })
  const { x, y, width, height } = (await locator.boundingBox())!
  return { x: x + width / 2, y: y + height / 2 }
}

/** Swipes a window down by its top, to close it on a phone */
export async function swipeDown(page: Page, modal: Locator) {
  // clicks nothing, only waits until the window has stopped moving
  await button(modal, 'Close').click({ trial: true })
  const { y, height } = (await button(modal, 'Close').boundingBox())!
  const x = page.viewportSize()!.width / 2
  await swipe(page, { x, y: y + height / 2 }, { x, y: y + 500 })
}
