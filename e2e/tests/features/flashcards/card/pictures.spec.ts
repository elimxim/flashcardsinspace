import type { Locator, Page } from '@playwright/test'
import {
  chooseFile,
  choosePicture,
  fillSides,
  refuseOnce,
  removePicture,
  type Side,
  sideGroup,
} from '../../../helpers/card-editor.ts'
import {
  addFlashcard,
  expectWaiting,
  openControlPanel,
  openLater,
  openNewFlashcard,
} from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import {
  cardPictures,
  expectColors,
  fullPicture,
  type PictureFile,
  pictureFile,
} from '../../../helpers/pictures.ts'
import { startReview } from '../../../helpers/review.ts'
import {
  editFromGallery,
  expectShown,
  openEditor,
  openFromGallery,
  shownSide,
} from '../../../helpers/space-card.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, expectToast, input, marked, sentTo } from '../../../helpers/ui.ts'

const HOLD_TIME = 1_500
const LARGE = { width: 4_000, height: 3_000 }

test('should show the pictures of both sides in the gallery and in a review', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  const modal = await editFromGallery(page, 'Mars')
  await choosePicture(page, modal, 'Front side', await pictureFile(page, 'red'))
  await choosePicture(page, modal, 'Back side', await pictureFile(page, 'blue'))
  await save(modal)
  await expectColors(cardPictures(page), ['red', 'blue'])
  await page.keyboard.press('Escape')
  await expectColors(tile(page, 'Mars'), ['red'])

  await page.reload()
  await expectColors(tile(page, 'Mars'), ['red'])
  await tile(page, 'Mars').click()
  await expectColors(cardPictures(page), ['red', 'blue'])
  await expectShown(page, ['Mars', backSideOf('Mars')])

  await openLater(page, setId)
  await startReview(page)
  await expectColors(cardPictures(page), ['red', 'blue'])
  await expectShown(page, ['Mars', backSideOf('Mars')])
})

test('should replace a picture in a review, and remove it in the gallery', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await addPicture(page, 'Mars', 'Front side', await pictureFile(page, 'red'))
  await openLater(page, setId)
  await startReview(page)
  const modal = await openEditor(page)
  await chooseFile(page, modal, 'Front side', await pictureFile(page, 'blue'))
  await save(modal)
  await expectColors(cardPictures(page), ['blue'])

  await page.goto('/flashcards-gallery')
  await expectColors(tile(page, 'Mars'), ['blue'])
  await tile(page, 'Mars').click()
  await openEditor(page)
  await removePicture(modal, 'Front side')
  await save(modal)
  await expect(cardPictures(page)).toHaveCount(0)
  await page.keyboard.press('Escape')
  await expect(page.getByRole('paragraph')).toHaveCount(0)
  await expect(page.getByText('Mars', { exact: true })).toBeVisible()
  await page.reload()
  await expect(page.getByText('Mars', { exact: true })).toBeVisible()
  await expect(tile(page, 'Mars')).toHaveCount(0)
})

test('should replace a picture with another one of the same size', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await addPicture(page, 'Mars', 'Front side', await pictureFile(page, 'red'))
  const modal = await openEditor(page)
  await chooseFile(page, modal, 'Front side', await pictureFile(page, 'lime'))
  await save(modal)
  await expectColors(cardPictures(page), ['lime'])
  await page.reload()
  await expectColors(tile(page, 'Mars'), ['lime'])
})

test('should not lose a picture when the flashcard is saved right after choosing it', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const processPictures = await holdProcessing(page)
  const modal = await openNewFlashcard(page)
  await fillSides(modal, 'Mars', 'The red one')
  await chooseFile(page, modal, 'Front side', await pictureFile(page, 'red'))
  await expect(button(modal, 'Create')).toBeDisabled()
  await page.keyboard.press('Control+Enter')
  processPictures()
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()

  await button(page, 'Gallery').click()
  await expectColors(tile(page, 'Mars'), ['red'])
  await tile(page, 'Mars').click()
  const editor = await openEditor(page)
  await input(editor, 'Back side').fill('The blue one')
  await chooseFile(page, editor, 'Front side', await pictureFile(page, 'blue', LARGE))
  await save(editor)
  await expectShown(page, ['Mars', 'The blue one'])
  await expectColors(cardPictures(page), ['blue'])
})

test('should not take over a picture that was still being processed when the window was closed', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const processPictures = await holdProcessing(page)
  const modal = await openNewFlashcard(page)
  await chooseFile(page, modal, 'Front side', await pictureFile(page, 'red'))
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()
  processPictures()

  await openNewFlashcard(page)
  await choosePicture(page, modal, 'Back side', await pictureFile(page, 'blue'))
  await expect(modal.getByRole('img', { name: 'Picture preview' })).toHaveCount(1)
  await button(modal, 'Create').click()
  await expect(marked(page, 'Front side')).toBeVisible()
})

test('should not add the picture again to the next one when adding several in a row', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await button(modal, 'Infinite loop').click()
  await fillSides(modal, 'Mars', 'The red one')
  await choosePicture(page, modal, 'Front side')
  await button(modal, 'Create').click()
  await expect(input(modal, 'Front side')).toHaveValue('')
  await fillSides(modal, 'Venus', 'The bright one')
  await button(modal, 'Create').click()
  await expect(input(modal, 'Front side')).toHaveValue('')
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()

  await button(page, 'Gallery').click()
  await expectColors(tile(page, 'Mars'), ['red'])
  await page.getByText('Venus', { exact: true }).click()
  await expectShown(page, ['Venus', 'The bright one'])
  await expect(cardPictures(page)).toHaveCount(0)
})

test('should need a text only when there is no picture, and take the same picture again', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  const red = await pictureFile(page, 'red')
  await input(modal, 'Back side').fill('The red one')
  await choosePicture(page, modal, 'Front side', red)
  await removePicture(modal, 'Front side')
  await button(modal, 'Create').click()
  await expect(marked(page, 'Front side')).toBeVisible()
  await expect(button(modal, 'Create')).toBeDisabled()

  await choosePicture(page, modal, 'Front side', red)
  await expect(marked(page, 'Front side')).toBeHidden()
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()
  await button(page, 'Gallery').click()
  await expectColors(tile(page, 'Picture'), ['red'])
})

test('should show a photo upright when it was taken with a turned phone', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const photo = await pictureFile(page, 'red', { width: 400, height: 200, mimeType: 'image/jpeg' })
  await addPicture(page, 'Mars', 'Front side', turned(photo))
  await button(page, 'Open picture').click()
  await expect
    .poll(async () => {
      const box = await fullPicture(page).boundingBox()
      return box && Math.round((box.height / box.width) * 10) / 10
    })
    .toBe(2)
})

test('should open the picture of the flashcard in full size, and close only it', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { SP: ['Mars'] })
  await addPicture(page, 'Mars', 'Front side')
  const closeWays = [
    () => fullPicture(page).click(),
    () => page.mouse.click(5, 5),
    () => page.keyboard.press('Escape'),
  ]
  const closeEachWay = async () => {
    for (const close of closeWays) {
      await button(page, 'Open picture').click()
      await expectColors(fullPicture(page), ['red'])
      await close()
      await expect(fullPicture(page)).toBeHidden()
      await expectFrontSide(page, 'Mars')
    }
  }
  await closeEachWay()

  await openControlPanel(page)
  await button(page, 'Enter Outer Space').click()
  await closeEachWay()
})

test('should not save or remove the flashcard with the keys pressed over the full size', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const modal = await editFromGallery(page, 'Mars')
  await choosePicture(page, modal, 'Front side')
  await button(modal, 'View the picture').click()
  await expect(fullPicture(page)).toBeVisible()
  await page.keyboard.press('Enter')
  await page.keyboard.press('Delete', { delay: HOLD_TIME })
  await expect(fullPicture(page)).toBeVisible()
  await page.keyboard.press('Escape')
  await expect(fullPicture(page)).toBeHidden()
  await expect(modal).toBeVisible()

  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()
  await expect(cardPictures(page)).toHaveCount(0)
  await expectShown(page, ['Mars', backSideOf('Mars')])
})

test('should not show the picture of the previous flashcard in a review', async ({ page, api }) => {
  const names = ['Mars', 'Venus']
  await createSet(api, 'Planets', { SP: names })
  await addPicture(page, 'Mars', 'Front side')
  await openControlPanel(page)
  await button(page, 'Enter Outer Space').click()
  const first = await page.getByRole('paragraph').first().innerText()
  const second = names.find((it) => it !== first)!
  const expectOnlyItsPicture = async (name: string) => {
    await expectShown(page, [name, backSideOf(name)])
    await expectColors(cardPictures(page), name === 'Mars' ? ['red'] : [])
  }
  await expectOnlyItsPicture(first)
  await button(page, 'Next').click()
  await expectOnlyItsPicture(second)
  await button(page, 'Prev').click()
  await expectOnlyItsPicture(first)
})

test('should not show a picture that was removed in another tab, and need a text again', async ({
  page,
  api,
  context,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await addPicture(page, 'Mars', 'Front side')
  await page.reload()
  await expect(tile(page, 'Mars')).toBeVisible()
  const otherTab = await context.newPage()
  await otherTab.goto('/flashcards-gallery')
  await tile(otherTab, 'Mars').click()
  const otherEditor = await openEditor(otherTab)
  await removePicture(otherEditor, 'Front side')
  await save(otherEditor)

  await tile(page, 'Mars').click()
  await expect(cardPictures(page)).toHaveCount(0)
  const modal = await openEditor(page)
  await input(modal, 'Front side').fill('')
  await button(modal, 'Save').click()
  await expect(marked(page, 'Front side')).toBeVisible()
})

test('should show a loader until the picture is loaded', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'] })
  await addPicture(page, 'Mars', 'Front side', await pictureFile(page, 'red'))
  const modal = await openEditor(page)
  await choosePicture(page, modal, 'Back side', await pictureFile(page, 'blue'))
  await save(modal)

  for (const path of ['/flashcards-gallery', '/waiting-room']) {
    const loadPictures = await holdPictures(page)
    await page.goto(path)
    await tile(page, 'Mars').click()
    await expect(pictureLoader(page)).toHaveCount(1)
    // the front side already shows the small picture of the tile
    await expectColors(cardPictures(page), ['red'])
    await expectShown(page, ['Mars', backSideOf('Mars')])
    await loadPictures()
    await expectColors(cardPictures(page), ['red', 'blue'])
    await expect(pictureLoader(page)).toHaveCount(0)
    await page.unrouteAll()
  }
})

test('should show no loader for a fast picture, and not flash it for a slower one', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  const tall = await pictureFile(page, 'blue', { width: 200, height: 400 })
  await addPicture(page, 'Mars', 'Back side', tall)
  const openWithPausedClock = async () => {
    const loadPictures = await holdPictures(page)
    await page.goto('/flashcards-gallery')
    await expect(page.getByText('Mars', { exact: true })).toBeVisible()
    await page.clock.install()
    await page.clock.pauseAt(Date.now() + 60_000)
    await page.getByText('Mars', { exact: true }).click()
    await expectShown(page, ['Mars', backSideOf('Mars')])
    return loadPictures
  }

  const loadFast = await openWithPausedClock()
  await page.clock.runFor(150)
  await expect(pictureLoader(page)).toHaveCount(0)
  await loadFast()
  await expectColors(cardPictures(page), ['blue'])
  await page.clock.runFor(1_000)
  await expect(pictureLoader(page)).toHaveCount(0)
  await expectColors(cardPictures(page), ['blue'])

  await page.unrouteAll()
  const loadSlower = await openWithPausedClock()
  await page.clock.runFor(250)
  await expect(pictureLoader(page)).toHaveCount(1)
  await loadSlower()
  await page.clock.runFor(700)
  await expect(pictureLoader(page)).toHaveCount(1)
  await expect(cardPictures(page)).toHaveCount(0)
  // clicks nothing, only waits until the flashcard has stopped growing
  await page.getByRole('paragraph').first().click({ trial: true })
  const loaderBox = (await pictureLoader(page).boundingBox())!
  await page.clock.runFor(200)
  await expectColors(cardPictures(page), ['blue'])
  const pictureBox = (await cardPictures(page).boundingBox())!
  for (const key of ['x', 'y', 'width', 'height'] as const) {
    expect(pictureBox[key]).toBeCloseTo(loaderBox[key], 0)
  }
  await expect(pictureLoader(page)).toHaveCount(0)
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should add a picture with taps, and fit its full size into the screen', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    const group = sideGroup(modal, 'Front side')
    const file = await pictureFile(page, 'red', LARGE)
    await button(group, 'Picture options').tap()
    const chooser = page.waitForEvent('filechooser')
    await button(group, 'Choose a picture').tap()
    await (await chooser).setFiles(file)
    await button(group, 'View the picture').tap()
    await expectInsideScreen(page, fullPicture(page))
    await fullPicture(page).tap()
    await expect(fullPicture(page)).toBeHidden()
    await button(modal, 'Save').tap()
    await expect(modal).toBeHidden()

    await button(page, 'Open picture').tap()
    await expectInsideScreen(page, fullPicture(page))
    await fullPicture(page).tap()
    await expect(fullPicture(page)).toBeHidden()
    await expectFrontSide(page, 'Mars')
  })
})

test('should not take over a slow picture of another flashcard', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  await addPicture(page, 'Mars', 'Back side')
  const uploads = sentTo(page, '/picture', 'POST')
  const loadPictures = await holdPictures(page)
  const modal = await editFromGallery(page, 'Mars')
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()
  await page.keyboard.press('Escape')
  await page.getByText('Venus', { exact: true }).click()
  await openEditor(page)
  await loadPictures()

  await input(modal, 'Front side').fill('Earth')
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  await expectShown(page, ['Earth', backSideOf('Venus')])
  expect(uploads).toEqual([])
})

test('should keep a new picture that was chosen before the old one is loaded', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await addPicture(page, 'Mars', 'Back side')
  const uploads = sentTo(page, '/picture', 'POST')
  const loadPictures = await holdPictures(page)
  const modal = await editFromGallery(page, 'Mars')
  await choosePicture(page, modal, 'Back side')
  await loadPictures()

  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
  expect(uploads).toHaveLength(1)
})

test.describe('with an error', () => {
  test.use({
    allowedErrors: ['status of 400', 'status of 404', 'ERR_FAILED', 'failed to process image'],
  })

  test('should refuse a file that is not a picture or is too large, and keep the old one', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    await addPicture(page, 'Mars', 'Front side')
    const modal = await openEditor(page)
    const text = { name: 'notes.txt', mimeType: 'text/plain', buffer: Buffer.from('Mars') }
    await chooseFile(page, modal, 'Front side', text)
    await expectToast(page, 'Make sure the file is a valid image')
    const huge = { name: 'huge.png', mimeType: 'image/png', buffer: Buffer.alloc(31 * 1024 * 1024) }
    await chooseFile(page, modal, 'Front side', huge)
    await expectToast(page, 'no larger than 30 MB')
    await expectColors(modal.getByRole('img', { name: 'Picture preview' }), ['red'])
    await expect(button(modal, 'Save')).toBeDisabled()
  })

  test('should show no loader when the picture could not be loaded, or when there is none', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
    await addPicture(page, 'Mars', 'Back side')
    const loadPictures = await holdPictures(page, { refuse: true })
    await page.goto('/flashcards-gallery')
    await page.getByText('Mars', { exact: true }).click()
    await expect(pictureLoader(page)).toHaveCount(1)
    await loadPictures()
    await expectToast(page, 'Could not load the flashcard media')
    await expect(pictureLoader(page)).toHaveCount(0)
    await expectShown(page, ['Mars', backSideOf('Mars')])

    await page.keyboard.press('Escape')
    await page.getByText('Venus', { exact: true }).click()
    await expectShown(page, ['Venus', backSideOf('Venus')])
    await expect(pictureLoader(page)).toHaveCount(0)
  })

  test('should save the other side when the picture could not be loaded, and keep the picture', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await save(modal)
    await page.route('**/picture?side=*', (route) => route.fulfill({ status: 400, json: {} }))

    await page.goto('/flashcards-gallery')
    await tile(page, 'Picture').click()
    await openEditor(page)
    await expectToast(page, 'Could not fetch the picture')
    await input(modal, 'Back side').fill('The red one')
    await save(modal)
    await page.unrouteAll()
    await page.goto('/flashcards-gallery')
    await tile(page, 'Picture').click()
    await expectColors(cardPictures(page), ['red'])
    await expect(page.getByRole('paragraph')).toHaveText(['The red one'])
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

  test('should keep the old text when the picture that replaces it could not be uploaded', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    await refuseOnce(page, 'picture', 'FRONT')
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not upload the picture')
    await button(modal, 'Cancel').click()
    await editFromGallery(page, 'Mars')

    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await page.goto('/flashcards-gallery')
    await expect(page.getByRole('img', { name: 'Picture' })).toBeVisible()
    await expect(page.getByText('Mars', { exact: true })).toHaveCount(0)
  })

  test('should keep the picture when the text that replaces it could not be saved', async ({
    page,
    api,
  }) => {
    const picture = page.getByRole('img', { name: 'Picture' })
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    await choosePicture(page, modal, 'Front side')
    await input(modal, 'Front side').fill('')
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()

    await page.goto('/flashcards-gallery')
    await picture.click()
    await button(page, 'Edit flashcard').first().click()
    await button(sideGroup(modal, 'Front side'), 'Picture options').click()
    await button(sideGroup(modal, 'Front side'), 'Remove the picture').click()
    await input(modal, 'Front side').fill('Venus')
    await page.route(
      /\/flashcards\/\d+$/,
      (route) => route.fulfill({ status: 400, json: {} }),
      { times: 1 },
    )
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not update the flashcard')
    await page.goto('/flashcards-gallery')
    await expect(picture).toBeVisible()
  })

  test('should remove the picture although the answer of the server got lost', async ({
    page,
    api,
  }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    await addPicture(page, 'Mars', 'Back side')
    const modal = await editFromGallery(page, 'Mars')
    const back = sideGroup(modal, 'Back side')
    await button(back, 'Picture options').click()
    await button(back, 'Remove the picture').click()
    let sent = 0
    await page.route(/\/picture\/\d+$/, async (route) => {
      sent++
      if (sent > 1) return route.fallback()
      await route.fetch()
      await route.abort()
    })
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()
    await expect(page.getByText(/^Could not/)).toHaveCount(0)
    expect(sent).toBe(2)

    await openFromGallery(page, 'Mars')
    await expectShown(page, ['Mars', backSideOf('Mars')])
    await expect(button(page, 'Open picture')).toHaveCount(0)
  })

  test('should not keep a new picture that was removed before the next try', async ({
    page,
    api,
  }) => {
    const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    await page.route('**/picture', async (route) => {
      await connected
      await route.continue()
    })
    await refuseOnce(page, 'picture', 'BACK')
    await choosePicture(page, modal, 'Front side')
    await choosePicture(page, modal, 'Back side')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not upload the picture')
    // the other picture is still on its way
    await expect(button(modal, 'Cancel')).toBeDisabled()
    await page.keyboard.press('Escape')
    await expect(modal).toBeVisible()
    connect()

    await button(sideGroup(modal, 'Front side'), 'Remove the picture').click()
    await button(modal, 'Save').click()
    await expect(modal).toBeHidden()

    await page.goto('/flashcards-gallery')
    await expect(page.getByText('Mars', { exact: true })).toBeVisible()
    await expect(page.getByRole('img', { name: 'Mars' })).toHaveCount(0)
  })
})

async function addPicture(page: Page, frontSide: string, side: Side, picture?: PictureFile) {
  const modal = await editFromGallery(page, frontSide)
  await choosePicture(page, modal, side, picture)
  await save(modal)
}

async function save(modal: Locator) {
  await button(modal, 'Save').click()
  await expect(modal).toBeHidden()
}

/** The picture on a tile of the gallery: it's named as the text that it replaces */
function tile(page: Page, name: string) {
  return page.getByRole('button').getByRole('img', { name, exact: true })
}

function pictureLoader(page: Page) {
  return page.getByRole('status', { name: 'Loading the picture' })
}

/** Clicks nothing, only checks that the front side is the one that could be clicked */
async function expectFrontSide(page: Page, text: string) {
  await page.getByText(text, { exact: true }).click({ trial: true })
}

async function expectInsideScreen(page: Page, picture: Locator) {
  const screen = page.viewportSize()!
  await expect(picture).toBeVisible()
  await expect
    .poll(async () => {
      const { x, y, width, height } = (await picture.boundingBox())!
      return x >= 0 && y >= 0 && x + width <= screen.width && y + height <= screen.height
    })
    .toBe(true)
}

/** Writes into the photo that it has to be turned by 90 degrees, as phones do */
function turned(photo: PictureFile): PictureFile {
  const orientation = Buffer.from(
    'ffe1002245786966000049492a000800000001001201030001000000060000000000000000',
    'hex',
  )
  const { buffer } = photo
  return { ...photo, buffer: Buffer.concat([buffer.subarray(0, 2), orientation, buffer.subarray(2)]) }
}

/** Chosen pictures are processed only when the returned function is called */
async function holdProcessing(page: Page) {
  const { promise: allowed, resolve: allow } = Promise.withResolvers<void>()
  await page.route(/image-encoder/, async (route) => {
    await allowed
    // the window may be closed meanwhile
    await route.continue().catch(() => {})
  })
  return allow
}

/** Pictures are loaded, or refused, only when the returned function is called */
async function holdPictures(page: Page, { refuse = false } = {}) {
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  const loading: Promise<void>[] = []
  await page.route('**/picture?side=*', (route) => {
    const load = async () => {
      const response = await route.fetch()
      await connected
      await route.fulfill(refuse ? { status: 400, json: {} } : { response })
    }
    // a picture that isn't needed any more can't be delivered
    loading.push(load().catch(() => {}))
  })
  return async () => {
    connect()
    await Promise.all(loading)
  }
}
