import type { Locator, Page, Route } from '@playwright/test'
import { choosePicture, fillSides, refuseOnce, sideGroup } from '../../../helpers/card-editor.ts'
import {
  addFlashcard,
  expectStages,
  expectWaiting,
  openControlPanel,
  openNewFlashcard,
  openSidebar,
  setCard,
} from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, expectToast, input, marked, sentTo, swipe } from '../../../helpers/ui.ts'

test('should put a new flashcard into the Waiting Room of the open set', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'], S1: ['Venus'] })
  await createSet(api, 'Stars')
  await openControlPanel(page)
  await openSidebar(page)
  await addFlashcard(page, 'Earth', 'The blue one')

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectWaiting(page, 2)
    await expectStages(page, { 1: 1 })
    await expect(setCard(page, 'Planets')).toHaveText(/^\s*Planets\s*English\s*3\s*$/)
    await expect(setCard(page, 'Stars')).toHaveText(/^\s*Stars\s*English\s*0\s*$/)
  }

  await button(page, 'Waiting Room').click()
  await expect(page.getByText('Mars', { exact: true })).toBeVisible()
  await page.getByText('Earth', { exact: true }).click()
  await expect(page.getByRole('paragraph').filter({ hasText: 'The blue one' })).toHaveCount(1)
})

test('should add several flashcards in a row with the keyboard', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await button(modal, 'Infinite loop').click()

  for (const [index, frontSide] of ['Mars', 'Venus', 'Earth'].entries()) {
    if (index === 0) await input(modal, 'Front side').focus()
    await expect(input(modal, 'Front side')).toBeFocused()
    await page.keyboard.type(frontSide)
    await input(modal, 'Back side').focus()
    await page.keyboard.type(backSideOf(frontSide))
    await page.keyboard.press('Control+Enter')
    await expect(input(modal, 'Front side')).toHaveValue('')
    await expect(input(modal, 'Back side')).toHaveValue('')
    await expectWaiting(page, index + 1)
  }
  await page.keyboard.press('Escape')
  await expect(modal).toBeHidden()

  await addFlashcard(page, 'Pluto', backSideOf('Pluto'))
  await page.reload()
  await button(page, 'Waiting Room').click()
  for (const frontSide of ['Mars', 'Venus', 'Earth', 'Pluto']) {
    await expect(page.getByText(frontSide, { exact: true })).toBeVisible()
  }
})

test('should refuse an empty and a too long side until they are changed', async ({ page, api }) => {
  const tooLong = 'Your text has its own gravity! Maximum 512 characters.'
  const sent = sentTo(page, '/flashcards', 'POST')
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await button(modal, 'Create').click()
  await expect(marked(page, 'Front side')).toBeVisible()
  await expect(marked(page, 'Back side')).toBeVisible()
  await expect(button(modal, 'Create')).toBeDisabled()
  await fillSides(modal, 'Mars', 'The red one')

  for (const side of ['Front side', 'Back side'] as const) {
    for (const text of [' \n ', 'x'.repeat(513)]) {
      await input(modal, side).fill(text)
      await button(modal, 'Create').click()
      await expect(page.getByText(/^(Front|Back) side!$/)).toHaveText(`${side}!`)
      await expect(sideGroup(modal, side).getByText(tooLong)).toHaveCount(text.trim() ? 1 : 0)
      await expect(button(modal, 'Create')).toBeDisabled()

      await input(modal, side).fill('Mars')
      await expect(marked(page, side)).toBeHidden()
      await expect(modal.getByText(tooLong)).toHaveCount(0)
      await expect(button(modal, 'Create')).toBeEnabled()
    }
  }
  expect(sent).toEqual([])
})

test('should take 512 characters, without the spaces around them', async ({ page, api }) => {
  const text = `Mars ${'x'.repeat(507)}`
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await addFlashcard(page, `\n ${text} \n`, 'The red one')

  await openFromGallery(page, 'Mars')
  await expect.poll(() => shownSide(page, 'Mars').innerText()).toBe(text)
})

test('should show where the same flashcard already is', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'], S1: ['Venus'], S5: ['Earth'], SP: ['Pluto'] })
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  const hints = {
    Mars: 'waiting for its first review',
    Venus: 'orbiting at Stage 1.',
    Earth: 'orbiting at Stage 5.',
    Pluto: 'drifting in outer space',
  }

  for (const [frontSide, hint] of Object.entries(hints)) {
    await fillSides(modal, frontSide, backSideOf(frontSide))
    await expect(modal.getByText(hint)).toBeVisible()
  }

  await input(modal, 'Back side').fill('Another one')
  await expect(modal.getByText('Echo detected')).toHaveCount(0)
})

test('should allow the same flashcard again, and also show a hint for one that was just added', async ({
  page,
  api,
}) => {
  const hint = 'waiting for its first review'
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await button(modal, 'Infinite loop').click()
  await fillSides(modal, 'Mars', 'The red one')
  await button(modal, 'Create').click()
  await expect(input(modal, 'Front side')).toHaveValue('')

  await fillSides(modal, ' mars', 'THE RED  ONE')
  await expect(modal.getByText(hint)).toBeVisible()
  await button(modal, 'Create').click()
  await expect(input(modal, 'Front side')).toHaveValue('')
  await expect(modal.getByText(hint)).toHaveCount(0)
  await expectWaiting(page, 2)
})

test('should show the text exactly as it was typed', async ({ page, api }) => {
  const front = 'two  spaces\n\n<b>html</b> &amp; 👩‍🚀 {{ 1 + 1 }}\n  \'quotes\' "too"'
  const back = 'مرحبا بالعالم!\nשלום, עולם!'
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await addFlashcard(page, front, back)

  await openFromGallery(page, 'two')
  await expect.poll(() => shownSide(page, 'html').innerText()).toBe(front)
  await expect.poll(() => shownSide(page, 'עולם').innerText()).toBe(back)

  await button(page, 'Edit flashcard').first().click()
  const modal = dialog(page, 'Edit Flashcard')
  await expect(input(modal, 'Front side')).toHaveValue(front)
  await expect(input(modal, 'Back side')).toHaveValue(back)
})

test('should end a right-to-left text on the left', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await addFlashcard(page, 'مرحبا!', 'שלום!')

  await page.goto('/flashcards-gallery')
  const tile = page.getByText('مرحبا!', { exact: true })
  expect(await endsOnTheLeft(tile)).toBe(true)
  await tile.click()
  expect(await endsOnTheLeft(shownSide(page, 'مرحبا!'))).toBe(true)
  // the back is mirrored until the flashcard is flipped
  await shownSide(page, 'مرحبا!').click()
  await expect.poll(() => endsOnTheLeft(shownSide(page, 'שלום!'))).toBe(true)
})

test('should add nothing when the window is closed, and forget what was typed', async ({
  page,
  api,
}) => {
  const sent = sentTo(page, '/flashcards', 'POST')
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = dialog(page, 'New Flashcard')
  const ways = [
    () => button(modal, 'Cancel').click(),
    () => button(modal, 'Close').click(),
    () => page.keyboard.press('Escape'),
    () => button(modal, 'Cancel').press('Enter'),
  ]

  for (const close of ways) {
    await openNewFlashcard(page)
    await expect(input(modal, 'Front side')).toHaveValue('')
    await expect(input(modal, 'Back side')).toHaveValue('')
    await expect(page.getByText(/^(Front|Back) side!$/)).toHaveCount(0)
    await input(modal, 'Front side').fill('Mars')
    await button(modal, 'Create').click()
    await expect(marked(page, 'Back side')).toBeVisible()
    await input(modal, 'Back side').fill('The red one')
    await close()
    await expect(modal).toBeHidden()
  }
  expect(sent).toEqual([])
  await page.reload()
  await expectWaiting(page, 0)
})

test('should add a line with Enter, and the flashcard with Ctrl + Enter', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await expect(input(modal, 'Front side')).toBeFocused()
  await page.keyboard.type('Mars')
  await page.keyboard.press('Enter')
  await page.keyboard.type('Venus')
  await input(modal, 'Back side').fill('Planets')
  await input(modal, 'Back side').press('Control+Enter')

  await expect(modal).toBeHidden()
  await openFromGallery(page, 'Mars')
  await expect.poll(() => shownSide(page, 'Mars').innerText()).toBe('Mars\nVenus')
})

test('should type in full size, leave it with Escape, and show an error of the other side', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  const frontSide = sideGroup(modal, 'Front side')
  await button(frontSide, 'Full size').click()
  await expectToCover(frontSide, button(modal, 'Cancel'))
  await input(modal, 'Front side').fill('Mars')
  await page.keyboard.press('Escape')
  await expect(button(frontSide, 'Full size')).toBeVisible()
  await expect(input(modal, 'Front side')).toHaveValue('Mars')

  await button(frontSide, 'Full size').click()
  await input(modal, 'Front side').press('Control+Enter')
  await expect(button(frontSide, 'Full size')).toBeVisible()
  await expect(marked(page, 'Back side')).toBeVisible()

  await input(modal, 'Back side').fill('The red one')
  await button(sideGroup(modal, 'Back side'), 'Full size').click()
  await input(modal, 'Back side').press('Control+Enter')
  await expect(modal).toBeHidden()
  await expectWaiting(page, 1)
})

test('should add one flashcard on a double click', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await fillSides(modal, 'Mars', 'The red one')
  await button(modal, 'Create').dblclick()

  await expect(modal).toBeHidden()
  await page.reload()
  await expectWaiting(page, 1)
})

test('should keep the window until a slow save is done', async ({ page, api }) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await page.route('**/flashcards', async (route) => {
    await connected
    await route.continue()
  })
  const modal = await openNewFlashcard(page)
  await fillSides(modal, 'Mars', 'The red one')
  await button(modal, 'Create').click()
  await expect(button(modal, 'Cancel')).toBeDisabled()
  await page.keyboard.press('Escape')
  await button(modal, 'Close').click()
  await expect(modal).toBeVisible()
  connect()

  await expectWaiting(page, 1)
  await expect(modal).toBeHidden()
  await openSidebar(page)
  await expect(modal).toBeHidden()
})

test('should not lose what is typed during a slow save', async ({ page, api }) => {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await page.route(
    '**/flashcards',
    async (route) => {
      await connected
      await route.continue()
    },
    { times: 1 },
  )
  const modal = await openNewFlashcard(page)
  await button(modal, 'Infinite loop').click()
  await fillSides(modal, 'Mars', 'The red one')
  await button(modal, 'Create').click()
  await page.keyboard.type('too early')
  connect()

  await expectWaiting(page, 1)
  await expect(input(modal, 'Front side')).toBeFocused()
  await page.keyboard.type('Venus')
  await input(modal, 'Back side').fill('The bright one')
  await button(modal, 'Create').click()
  await expectWaiting(page, 2)
  await button(modal, 'Cancel').click()
  await button(page, 'Waiting Room').click()
  await expect(page.getByText('Mars', { exact: true })).toBeVisible()
  await expect(page.getByText('Venus', { exact: true })).toBeVisible()
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['ERR_INTERNET_DISCONNECTED', 'status of 400'] })

  test('should keep the text without connection, and add one flashcard when it is back', async ({
    page,
    context,
    api,
  }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    const modal = await openNewFlashcard(page)
    await fillSides(modal, 'Mars', 'The red one')
    await context.setOffline(true)
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not add the flashcard', { timeout: 15_000 })
    await expect(input(modal, 'Front side')).toHaveValue('Mars')
    await expect(input(modal, 'Back side')).toHaveValue('The red one')
    await expectWaiting(page, 0)

    await context.setOffline(false)
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 1)
    await page.reload()
    await expectWaiting(page, 1)
  })

  test('should add the flashcard only when its picture is uploaded', async ({ page, api }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'picture', 'FRONT')
    const modal = await openNewFlashcard(page)
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Back side').fill('The red one')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not upload the picture')
    await expect(button(modal, 'Create')).toBeEnabled()
    await expectWaiting(page, 0)

    await input(modal, 'Back side').fill('The dusty one')
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 1)
    await page.reload()
    await expectWaiting(page, 1)
    await button(page, 'Gallery').click()
    await page.getByRole('img', { name: 'Picture' }).click()
    await expect(shownSide(page, 'The dusty one')).toHaveCount(1)
  })

  test('should add nothing when the window is closed after a picture failed to upload', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'picture', 'FRONT')
    const modal = await openNewFlashcard(page)
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Back side').fill('The red one')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not upload the picture')
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 0)

    await addFlashcard(page, 'Venus', 'The bright one')
    await page.reload()
    await expectWaiting(page, 1)
    await button(page, 'Gallery').click()
    await expect(page.getByText('Venus', { exact: true })).toBeVisible()
    await expect(page.getByText('The red one')).toHaveCount(0)
  })

  test('should upload again only what is missing, and not keep a picture that was removed meanwhile', async ({
    page,
    api,
  }) => {
    const sent = sentTo(page, '/picture', 'POST')
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'picture', 'BACK')
    const modal = await openNewFlashcard(page)
    await fillSides(modal, 'Mars', 'The red one')
    await choosePicture(page, modal, 'Front side')
    await choosePicture(page, modal, 'Back side')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not upload the picture')
    await expect(button(modal, 'Create')).toBeEnabled()
    expect(sent).toHaveLength(2)

    await button(sideGroup(modal, 'Front side'), 'Remove the picture').click()
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    expect(sent).toHaveLength(3)

    // the tile shows a text only when its front side has no picture
    await openFromGallery(page, 'Mars')
    await expect(button(page, 'Open picture')).toHaveCount(1)
  })

  test('should add the flashcard with the next try when its last step fails', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'publish')
    const modal = await openNewFlashcard(page)
    await fillSides(modal, 'Mars', 'The red one')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not add the flashcard')
    await expectWaiting(page, 0)

    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 1)
    await page.reload()
    await expectWaiting(page, 1)
  })
})

test.describe('with a lost answer', () => {
  test.use({ allowedErrors: ['ERR_FAILED'] })

  test('should add one flashcard when an answer of the server gets lost or comes too late', async ({
    page,
    api,
  }) => {
    const { promise: tooLate, resolve: finish } = Promise.withResolvers<void>()
    await createSet(api, 'Planets')
    await openControlPanel(page)
    const saveWithoutAnswer = async (route: Route) => {
      await route.fetch()
      await route.abort()
    }
    await page.route('**/flashcards', saveWithoutAnswer, { times: 1 })
    await addFlashcard(page, 'Mars', 'The red one')
    await page.reload()
    await expectWaiting(page, 1)

    const saveTooLate = async (route: Route) => {
      await route.fetch()
      await tooLate
      await route.abort()
    }
    await page.route('**/flashcards', saveTooLate, { times: 1 })
    const modal = await openNewFlashcard(page)
    await fillSides(modal, 'Venus', 'The bright one')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not add the flashcard', { timeout: 15_000 })
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    finish()
    await page.reload()
    await expectWaiting(page, 2)
  })
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should add several flashcards with taps, one of them in full size', async ({ page, api }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await button(page, 'Add Flashcard').tap()
    const modal = dialog(page, 'New Flashcard')
    await button(modal, 'Infinite loop').tap()
    await fillSides(modal, 'Mars', 'The red one')
    await button(modal, 'Create').tap()
    await expect(input(modal, 'Front side')).toHaveValue('')

    const frontSide = sideGroup(modal, 'Front side')
    await button(frontSide, 'Full size').tap()
    await expectToCover(frontSide, modal.getByText('New Flashcard', { exact: true }))
    await input(modal, 'Front side').fill('Venus')
    await button(frontSide, 'Leave full size').tap()
    await input(modal, 'Back side').fill('The bright one')
    await button(modal, 'Create').tap()
    await expect(input(modal, 'Front side')).toHaveValue('')
    await button(modal, 'Close').tap()

    await expect(modal).toBeHidden()
    await expectWaiting(page, 2)
  })

  test('should add nothing when the window is swiped down, and bring it back during a slow save', async ({
    page,
    api,
  }) => {
    const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
    const sent = sentTo(page, '/flashcards', 'POST')
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await page.route('**/flashcards', async (route) => {
      await connected
      await route.continue()
    })
    const modal = await openNewFlashcard(page)
    await fillSides(modal, 'Mars', 'The red one')
    await swipeDown(page, modal)
    await expect(modal).toBeHidden()
    expect(sent).toEqual([])

    await openNewFlashcard(page)
    await expect(input(modal, 'Front side')).toHaveValue('')
    await fillSides(modal, 'Venus', 'The bright one')
    await button(modal, 'Create').tap()
    await expect(button(modal, 'Cancel')).toBeDisabled()
    await swipeDown(page, modal)
    await expect(input(modal, 'Front side')).not.toBeInViewport()
    await expect(input(modal, 'Front side')).toBeInViewport({ ratio: 1 })
    await expect(input(modal, 'Front side')).toHaveValue('Venus')
    connect()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 1)
  })
})

async function openFromGallery(page: Page, text: string) {
  await page.goto('/flashcards-gallery')
  await page.getByText(text).click()
  await expect(button(page, 'Edit flashcard').first()).toBeVisible()
}

/** A side of the open flashcard: both of them are on the page */
function shownSide(page: Page, text: string) {
  return page.getByRole('paragraph').filter({ hasText: text })
}

async function swipeDown(page: Page, modal: Locator) {
  // clicks nothing, only waits until the window has stopped moving
  await button(modal, 'Close').click({ trial: true })
  const { y, height } = (await button(modal, 'Close').boundingBox())!
  const x = page.viewportSize()!.width / 2
  await swipe(page, { x, y: y + height / 2 }, { x, y: y + 500 })
}

function endsOnTheLeft(text: Locator) {
  return text.evaluate((element) => {
    const node = element.firstChild as Text
    const left = (index: number) => {
      const range = document.createRange()
      range.setStart(node, index)
      range.setEnd(node, index + 1)
      return range.getBoundingClientRect().left
    }
    return left(node.length - 1) < left(0)
  })
}

async function expectToCover(element: Locator, covered: Locator) {
  await expect(async () => {
    const outer = (await element.boundingBox())!
    const inner = (await covered.boundingBox())!
    expect(outer.y).toBeLessThanOrEqual(inner.y)
    expect(outer.y + outer.height).toBeGreaterThanOrEqual(inner.y + inner.height)
  }).toPass({ timeout: 3_000 })
}
