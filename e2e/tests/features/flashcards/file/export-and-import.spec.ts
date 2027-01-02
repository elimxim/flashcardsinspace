import type { Locator, Page } from '@playwright/test'
import { readFile } from 'node:fs/promises'
import { choosePicture } from '../../../helpers/card-editor.ts'
import {
  expectOpen,
  expectWaiting,
  openControlPanel,
  openNewFlashcard,
  openSetSettings,
  openSidebar,
  setCard,
  setSettings,
} from '../../../helpers/control-panel.ts'
import { createSet } from '../../../helpers/flashcards.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, dialog, expectToast, input, toggle } from '../../../helpers/ui.ts'

// what a spreadsheet likes to take for something else
const TRICKY: [front: string, back: string][] = [
  ['Mars, Venus', 'say "hi"'],
  ['first line\nsecond line', 'a; b; c'],
  ['🚀 🪐', 'кошка'],
  ['007', '1/2'],
  ['10%', 'TRUE'],
  ['2024-01-05', '12:30'],
  ['=1+1', '1e5'],
  ['#N/A', '0.10'],
  ['<b>bold</b>', '&amp; &lt;'],
]

test('should export all flashcards to a file with the name of the set', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'], S1: ['Venus'], S3: ['Earth'], SP: ['Saturn'] })
  await openControlPanel(page)
  await openDownloads(page)

  const csv = await download(page, 'CSV')
  expect(csv.name).toBe('Planets.csv')
  const names = ['Mars', 'Venus', 'Earth', 'Saturn']
  expect(linesOf(csv.content)).toEqual(names.map((name) => `"${name}","${name}, back"`).sort())

  const xlsx = await download(page, 'XLSX')
  expect(xlsx.name).toBe('Planets.xlsx')
  expect(xlsx.content.subarray(0, 2).toString()).toBe('PK')
})

for (const format of ['CSV', 'XLSX'] as const) {
  test(`should import the exported ${format} file into another set`, async ({ page, api }) => {
    await createSet(api, 'Moons')
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await openSidebar(page)
    await openSet(page, 'Planets')
    await importFile(page, 'tricky.csv', csvOf(TRICKY))
    await expectWaiting(page, TRICKY.length)
    await openDownloads(page)
    const file = await download(page, format)
    await button(setSettings(page), 'Cancel').click()

    await openSet(page, 'Moons')
    await expectWaiting(page, 0)
    await importFile(page, file.name, file.content)

    for (const reload of [false, true]) {
      if (reload) await page.reload()
      await expectWaiting(page, TRICKY.length)
      await expect(setCard(page, 'Moons')).toHaveText(/Moons\s*English\s*9\s*$/)
    }
    await openDownloads(page)
    const { content } = await download(page, 'CSV')
    expect(content.toString()).toBe(csvOf(TRICKY))
    await button(setSettings(page), 'Cancel').click()
    await button(page, 'Gallery').click()
    await expect(page.getByText('007', { exact: true })).toBeVisible()
    await expect(page.getByText('<b>bold</b>', { exact: true })).toBeVisible()
  })
}

test('should understand the files of other programs', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)

  await importFile(page, 'semicolons.csv', 'Hello, you;Hallo, du\r\nYes, I do;Ja, ich auch\r\n')
  await expectWaiting(page, 2)
  await importFile(page, 'tabs.CSV', 'one\teins\ntwo\tzwei\nthree\tdrei')
  await expectWaiting(page, 5)
  await importFile(page, 'notes.csv', 'TABLE,Tisch,a note\n"chair; seat",Stuhl,"another, note"')
  await expectWaiting(page, 7)

  await openDownloads(page)
  const { content } = await download(page, 'CSV')
  expect(linesOf(content)).toEqual(
    [
      '"Hello, you","Hallo, du"',
      '"Yes, I do","Ja, ich auch"',
      '"one","eins"',
      '"two","zwei"',
      '"three","drei"',
      '"TABLE","Tisch"',
      '"chair; seat","Stuhl"',
    ].sort(),
  )
})

test('should skip duplicates, in the file and in the set', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'], S1: ['Venus'] })
  await openControlPanel(page)

  const modal = await chooseFile(
    page,
    'planets.csv',
    'Mars,"Mars, back"\n venus ,"Venus,  BACK"\nEarth,home\nEarth,home\nEarth,blue\nonly a front side\n,only a back side',
  )
  await expect(modal.getByText('5 flashcards parsed')).toBeVisible()
  await expect(modal.getByText('3 duplicates skipped')).toBeVisible()
  await expect(uploadButton(modal)).toHaveText(/Upload\s*2$/)
  await uploadButton(modal).click()
  await expectToast(page, '2 flashcards uploaded')
  await expectWaiting(page, 3)
})

test('should skip and count texts that are too long', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)

  const modal = await chooseFile(
    page,
    'long.csv',
    csvOf([
      ['a'.repeat(513), 'too long'],
      ['too long', 'b'.repeat(513)],
      ['c'.repeat(512), 'd'.repeat(512)],
    ]),
  )
  await expect(modal.getByText('3 flashcards parsed')).toBeVisible()
  await expect(modal.getByText('2 too long skipped')).toBeVisible()
  await expect(modal.getByText(/duplicate/)).toBeHidden()
  await uploadButton(modal).click()
  await expectToast(page, '1 flashcard uploaded')
  await expectWaiting(page, 1)

  await chooseFile(page, 'long.csv', csvOf([['a'.repeat(513), 'too long']]))
  await expectToast(page, 'No flashcards to upload')
  await expect(uploadButton(modal)).toBeDisabled()
})

for (const [name, content, message] of [
  ['only duplicates', csvOf([['Mars', 'Mars, back']]), 'All flashcards are duplicates'],
  ['nothing in it', '', 'No flashcards in the file'],
  ['only one column', 'Mars\nVenus', 'No flashcards in the file'],
  ['another encoding', Buffer.from([0xea, 0xee, 0xf8, 0x2c, 0x63]), 'Could not parse the file'],
] as const) {
  test(`should refuse a CSV file with ${name}`, async ({ page, api }) => {
    await createSet(api, 'Planets', { WR: ['Mars'] })
    await openControlPanel(page)
    await expectRefused(page, 'planets.csv', content, message)
  })
}

test('should refuse a broken XLSX file', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'] })
  await openControlPanel(page)
  await expectRefused(page, 'planets.xlsx', 'PK\x03\x04 broken', 'Could not parse the file')
})

for (const name of ['planets.pdf', 'planets-csv']) {
  test(`should refuse the file ${name}`, async ({ page, api }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await openFiles(page)
    await pickFile(page, name, 'Mars,red')
    await expectToast(page, 'Could not parse the file')
    await expect(setSettings(page)).toBeVisible()
    await expect(uploadWindow(page)).toBeHidden()
  })
}

test('should import nothing after Cancel, and take the same file again', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)

  for (const cancel of ['Cancel', 'Escape']) {
    const modal = await chooseFile(page, 'planets.csv', 'Mars,red')
    await expect(uploadButton(modal)).toBeEnabled()
    if (cancel === 'Cancel') await button(modal, 'Cancel').click()
    else await page.keyboard.press('Escape')
    await expect(modal).toBeHidden()
    await expectWaiting(page, 0)
  }

  const modal = await chooseFile(page, 'planets.csv', 'Mars,red')
  await expect(uploadButton(modal)).toBeEnabled()
  await page.keyboard.press('Enter')
  await expectToast(page, '1 flashcard uploaded')
  await expect(modal).toBeHidden()
  await expectWaiting(page, 1)
})

test('should forget a file that was cancelled while it was read', async ({ page, api }) => {
  await createSet(api, 'Planets', { WR: ['Mars'] })
  await openControlPanel(page)
  const modal = await chooseFile(page, 'duplicates.csv', csvOf([['Mars', 'Mars, back']]))
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()

  await chooseFile(page, 'planets.csv', 'Venus,hot\nEarth,home')
  await expect(modal.getByText('2 flashcards parsed')).toBeVisible()
  // the message about the first file would still be here
  expect(await page.getByRole('alert').count()).toBe(0)
  await uploadButton(modal).click()
  await expectToast(page, '2 flashcards uploaded')
  await expectWaiting(page, 3)
})

test.describe('when the server refuses', () => {
  test.use({ allowedErrors: ['status of 400'] })

  test('should keep the file for another try', async ({ page, api }) => {
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await page.route('**/flashcards/bulk', (route) => route.fulfill({ status: 400, json: {} }), {
      times: 1,
    })
    const modal = await chooseFile(page, 'planets.csv', 'Mars,red\nVenus,hot')
    await uploadButton(modal).click()
    await expectToast(page, 'Could not upload flashcards')
    await expect(modal).toBeVisible()
    await expectWaiting(page, 0)

    await uploadButton(modal).click()
    await expectToast(page, '2 flashcards uploaded')
    await expect(modal).toBeHidden()
    await expectWaiting(page, 2)
  })
})

test.describe('when the connection is lost', () => {
  test.use({ allowedErrors: ['ERR_'] })

  for (const back of [true, false]) {
    test(`should import only once if it is ${back ? 'back at once' : 'back later'}`, async ({
      page,
      api,
    }) => {
      await createSet(api, 'Planets', { WR: ['Mars'] })
      await openControlPanel(page)
      await page.route(
        '**/flashcards/bulk',
        async (route) => {
          await route.fetch()
          await route.abort('connectionreset')
        },
        { times: 1 },
      )
      if (!back) await page.route('**/flashcards?page=*', (route) => route.abort())
      const modal = await chooseFile(page, 'planets.csv', 'Venus,hot\nEarth,home')
      await uploadButton(modal).click()
      if (!back) {
        await expectToast(page, 'Could not upload flashcards', { timeout: 15_000 })
        await expectWaiting(page, 1)
        await page.unroute('**/flashcards?page=*')
        await uploadButton(modal).click()
      }

      await expectToast(page, '2 flashcards uploaded')
      await expect(modal).toBeHidden()
      for (const reload of [false, true]) {
        if (reload) await page.reload()
        await expectWaiting(page, 3)
      }
    })
  }
})

test('should not be cancelled or repeated while it uploads', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const { promise: released, resolve: release } = Promise.withResolvers<void>()
  let sent = 0
  await page.route('**/flashcards/bulk', async (route) => {
    sent++
    await released
    await route.continue()
  })
  const modal = await chooseFile(page, 'planets.csv', 'Mars,red')
  await expect(uploadButton(modal)).toBeEnabled()
  await page.keyboard.press('Enter')
  await expect(button(modal, 'Cancel')).toBeDisabled()
  await page.keyboard.press('Enter')
  await page.keyboard.press('Escape')
  await expect(modal).toBeVisible()

  release()
  await expect(modal).toBeHidden()
  await expectWaiting(page, 1)
  expect(sent).toBe(1)
})

test('should forget the unsaved settings when a file is chosen', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const settings = await openFiles(page)
  await input(settings, 'Name').fill('Moons')
  await pickFile(page, 'planets.csv', 'Mars,red')
  await expect(uploadButton(uploadWindow(page))).toBeEnabled()
  await button(uploadWindow(page), 'Cancel').click()

  await expectOpen(page, 'Planets')
  await openSetSettings(page)
  await expect(input(settings, 'Name')).toHaveValue('Planets')
  await expect(button(settings, 'Save')).toBeDisabled()
})

test('should close the window when the page is left', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  await button(page, 'Gallery').click()
  await expect(page).toHaveURL(/gallery/)
  await page.goBack()
  await expectWaiting(page, 0)
  const modal = await chooseFile(page, 'planets.csv', 'Mars,red')
  await expect(uploadButton(modal)).toBeEnabled()

  await page.goForward()
  await expect(page).toHaveURL(/gallery/)
  await expect(modal).toBeHidden()
  await page.goBack()
  await expectWaiting(page, 0)
  await expect(modal).toBeHidden()
})

test('should have nothing to download in an empty set', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const settings = await openFiles(page)
  await expect(button(settings, 'Download')).toBeDisabled()
  await pickFile(page, 'planets.csv', 'Mars,red')
  await uploadButton(uploadWindow(page)).click()
  await expect(uploadWindow(page)).toBeHidden()

  await openDownloads(page)
  expect(linesOf((await download(page, 'CSV')).content)).toEqual(['"Mars","red"'])
  await button(settings, 'Back').click()
  await expect(button(settings, 'Upload')).toBeVisible()
  await button(settings, 'Back').click()
  await expect(button(settings, 'Import / Export')).toBeVisible()
})

test('should export the texts of flashcards with pictures, and import those with both sides', async ({
  page,
  api,
}) => {
  await createSet(api, 'Moons')
  await createSet(api, 'Planets', { WR: ['Mars'] })
  await openControlPanel(page)
  await openSidebar(page)
  await openSet(page, 'Planets')
  const editor = await openNewFlashcard(page)
  await choosePicture(page, editor, 'Front side')
  await input(editor, 'Back side').fill('red; not blue')
  await button(editor, 'Create').click()
  await expect(editor).toBeHidden()
  await openDownloads(page)
  const file = await download(page, 'CSV')
  expect(linesOf(file.content)).toEqual(['"Mars","Mars, back"', ',"red; not blue"'].sort())
  await button(setSettings(page), 'Cancel').click()

  await openSet(page, 'Moons')
  const modal = await chooseFile(page, file.name, file.content)
  await expect(modal.getByText('1 flashcard parsed')).toBeVisible()
  await uploadButton(modal).click()
  await expectWaiting(page, 1)
})

test('should import 500 flashcards, also in vacation mode', async ({ page, api }) => {
  await createSet(api, 'Planets', { S1: ['Mars'] })
  await openControlPanel(page)
  await openSidebar(page)
  const settings = await openSetSettings(page)
  await toggle(settings, /vacation mode/).locator('..').click()
  await button(settings, 'Save').click()
  await expect(settings).toBeHidden()

  const rows = Array.from({ length: 500 }, (_, i): [string, string] => [`star ${i}`, `name ${i}`])
  const modal = await chooseFile(page, 'stars.csv', csvOf(rows))
  await expect(uploadButton(modal)).toHaveText(/Upload\s*500$/)
  await uploadButton(modal).click()
  await expectToast(page, '500 flashcards uploaded')

  for (const reload of [false, true]) {
    if (reload) await page.reload()
    await expectWaiting(page, 500)
    await expect(setCard(page, 'Planets')).toHaveText(/Planets\s*English\s*501\s*$/)
  }
})

test.describe('on a phone', () => {
  test.use({ viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true })

  test('should export and import with taps', async ({ page, api }) => {
    await createSet(api, 'Planets', { WR: ['Mars'] })
    await openControlPanel(page)
    const settings = await openSetSettings(page)
    await button(settings, 'Import / Export').tap()
    await button(settings, 'Download').tap()
    const started = page.waitForEvent('download')
    await button(settings, 'XLSX').tap()
    expect((await started).suggestedFilename()).toBe('Planets.xlsx')

    await button(settings, 'Back').tap()
    const chooser = page.waitForEvent('filechooser')
    await button(settings, 'Upload').tap()
    await (await chooser).setFiles(fileOf('planets.csv', 'Mars,"Mars, back"\nVenus,hot'))
    const modal = uploadWindow(page)
    await expect(modal.getByText('1 duplicate skipped')).toBeVisible()
    await uploadButton(modal).tap()
    await expectToast(page, '1 flashcard uploaded')
    await expectWaiting(page, 2)
  })
})

async function openSet(page: Page, name: string) {
  await setCard(page, name).click()
  await expectOpen(page, name)
}

/** Opens the set settings with the buttons to download and upload */
async function openFiles(page: Page) {
  const settings = await openSetSettings(page)
  await button(settings, 'Import / Export').click()
  await expect(button(settings, 'Upload')).toBeVisible()
  return settings
}

async function openDownloads(page: Page) {
  const settings = await openFiles(page)
  await button(settings, 'Download').click()
  await expect(button(settings, 'CSV')).toBeVisible()
}

async function download(page: Page, format: 'CSV' | 'XLSX') {
  const started = page.waitForEvent('download')
  await button(setSettings(page), format).click()
  const file = await started
  return { name: file.suggestedFilename(), content: await readFile(await file.path()) }
}

async function importFile(page: Page, name: string, content: string | Buffer) {
  const modal = await chooseFile(page, name, content)
  await uploadButton(modal).click()
  await expect(modal).toBeHidden()
}

/** Chooses a file in the set settings and returns the window that reads it */
async function chooseFile(page: Page, name: string, content: string | Buffer) {
  await openFiles(page)
  await pickFile(page, name, content)
  await expect(uploadWindow(page)).toBeVisible()
  return uploadWindow(page)
}

async function expectRefused(
  page: Page,
  name: string,
  content: string | Buffer,
  message: string,
) {
  const modal = await chooseFile(page, name, content)
  await expectToast(page, message)
  await expect(uploadButton(modal)).toBeDisabled()
  await page.keyboard.press('Enter')
  await expect(modal).toBeVisible()
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()
  await expectWaiting(page, 1)
}

async function pickFile(page: Page, name: string, content: string | Buffer) {
  const chooser = page.waitForEvent('filechooser')
  await button(setSettings(page), 'Upload').click()
  await (await chooser).setFiles(fileOf(name, content))
}

function fileOf(name: string, content: string | Buffer) {
  return { name, mimeType: 'application/octet-stream', buffer: Buffer.from(content) }
}

function uploadWindow(page: Page) {
  return dialog(page, 'Upload Flashcards')
}

/** It shows the number of flashcards too */
function uploadButton(modal: Locator) {
  return modal.getByRole('button', { name: /^Upload/ })
}

/** As the app exports it, with the mark that tells Excel the encoding */
function csvOf(rows: [front: string, back: string][]) {
  const quoted = (text: string) => `"${text.replaceAll('"', '""')}"`
  return '\uFEFF' + rows.map((row) => row.map(quoted).join(',')).join('\n')
}

/** The order of the flashcards in the file doesn't matter */
function linesOf(csv: Buffer) {
  return csv.toString().replace('\uFEFF', '').split('\n').sort()
}
