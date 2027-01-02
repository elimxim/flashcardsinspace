import { devices, type Locator, type Page } from '@playwright/test'
import {
  fillSides,
  holdLoading,
  refuseOnce,
  save,
  type Side,
  sideGroup,
} from '../../../helpers/card-editor.ts'
import {
  expectWaiting,
  openControlPanel,
  openLater,
  openNewFlashcard,
} from '../../../helpers/control-panel.ts'
import { backSideOf, createSet } from '../../../helpers/flashcards.ts'
import { startReview } from '../../../helpers/review.ts'
import { editFromGallery, openEditor, openFromGallery } from '../../../helpers/space-card.ts'
import { expect, test } from '../../../helpers/test.ts'
import { button, expectToast, input, marked, sentTo } from '../../../helpers/ui.ts'
import {
  addVoice,
  expectPlaying,
  expectSilence,
  FAKE_MICROPHONE,
  openVoiceOptions,
  recordVoice,
  removeVoice,
  startRecording,
  voiceButton,
} from '../../../helpers/voices.ts'

const LONGEST = 20_000

test.use(FAKE_MICROPHONE)

test('should add a flashcard with a voice, and play it on the right side', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await fillSides(modal, 'Mars', 'The red one')
  await recordVoice(modal, 'Back side')
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()

  const expectOnlyBackVoice = async () => {
    await expect(voiceButton(page, 'Front side')).toBeDisabled()
    await flip(page, 'Mars')
    await voiceButton(page, 'Back side').click()
    await expectPlaying(page, 'recorded')
    await expect(button(page, 'Stop the voice')).toBeVisible()
    // it ends by itself, and the click didn't turn the flashcard
    await expect(button(page, 'Stop the voice')).toBeHidden()
    await expectShownSide(page, 'The red one')
  }
  await openFromGallery(page, 'Mars')
  await expectOnlyBackVoice()
  await page.reload()
  await page.getByText('Mars', { exact: true }).click()
  await expectOnlyBackVoice()
})

test('should pause and continue a recording, and play it before it is saved', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await page.clock.install()
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  const group = sideGroup(modal, 'Front side')
  const time = group.getByText(/^\d\d:\d\d$/)
  await startRecording(modal, 'Front side')
  await expect(voiceButton(group)).toBeDisabled()
  await button(group, 'Pause recording').click()
  const paused = await time.innerText()
  await page.clock.fastForward(5_000)
  await expect(time).toHaveText(paused)
  await button(group, 'Continue recording').click()
  await page.clock.fastForward(5_000)
  await expect(time).toHaveText(/^00:0[6-9]$/)
  await button(group, 'Stop recording').click()

  await voiceButton(group).click()
  await expectPlaying(page, 'recorded')
})

test('should stop a recording after 20 seconds', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await page.clock.install()
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  const group = sideGroup(modal, 'Front side')
  await startRecording(modal, 'Front side')
  await page.clock.fastForward(LONGEST)
  await expect(button(group, 'Stop recording')).toBeDisabled()
  await voiceButton(group).click()
  await expectPlaying(page, 'recorded')
})

test('should replace a voice in a review, and remove it in the gallery', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await addVoice(api, setId, 'Mars', 'Front side', 20)
  await openLater(page, setId)
  await startReview(page)
  await playAndStop(page, 'Front side', 20)
  const modal = await openEditor(page)
  await playAndStop(page, 'Front side', 20, modal)
  await recordVoice(modal, 'Front side')
  await save(modal)
  await voiceButton(page, 'Front side').click()
  await expectPlaying(page, 'recorded')

  await openFromGallery(page, 'Mars')
  await voiceButton(page, 'Front side').click()
  await expectPlaying(page, 'recorded')
  await openEditor(page)
  await removeVoice(modal, 'Front side')
  await save(modal)
  await expect(voiceButton(page, 'Front side')).toBeDisabled()
  await openFromGallery(page, 'Mars')
  await expect(voiceButton(page, 'Front side')).toBeDisabled()
})

test('should save a new voice of the same size that was recorded before the old one is loaded', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await addVoice(api, setId, 'Mars', 'Back side', 20)
  const { promise: connected, resolve: connect } = Promise.withResolvers<void>()
  await page.route('**/audio?side=*', async (route) => {
    await connected
    await route.continue()
  })
  const modal = await editFromGallery(page, 'Mars')
  await recordVoice(modal, 'Back side')
  await addVoice(api, setId, 'Mars', 'Back side', 4, await sizeOfVoice(page))
  const loaded = page.waitForResponse('**/audio?side=BACK')
  connect()
  await (await loaded).finished()

  await save(modal)
  await flip(page, 'Mars')
  await voiceButton(page, 'Back side').click()
  await expectPlaying(page, 'recorded')
})

test('should keep a voice that is still being recorded when the flashcard is added', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await fillSides(modal, 'Mars', 'The red one')
  await startRecording(modal, 'Front side')
  // the recording is paused and out of sight
  await button(sideGroup(modal, 'Front side'), 'Voice options').click()
  await startRecording(modal, 'Back side')
  await button(modal, 'Create').click()
  await expect(modal).toBeHidden()

  await openFromGallery(page, 'Mars')
  await voiceButton(page, 'Front side').click()
  await expectPlaying(page, 'recorded')
  await flip(page, 'Mars')
  await voiceButton(page, 'Back side').click()
  await expectPlaying(page, 'recorded')
})

test('should keep a voice that is still being recorded when the flashcard is saved', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await addVoice(api, setId, 'Mars', 'Front side', 20)
  const modal = await editFromGallery(page, 'Mars')
  await expect(voiceButton(sideGroup(modal, 'Front side'))).toBeEnabled()
  await expect(button(modal, 'Save')).toBeDisabled()
  await startRecording(modal, 'Front side')
  await page.keyboard.press('Enter')
  await expect(modal).toBeHidden()
  await voiceButton(page, 'Front side').click()
  await expectPlaying(page, 'recorded')
})

test('should switch the microphone off after a recording, and forget one that was not finished', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await addVoice(api, setId, 'Mars', 'Front side', 20)
  const microphone = await watchMicrophone(page)
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await startRecording(modal, 'Front side')
  await microphone.expectOn(1)
  await button(sideGroup(modal, 'Front side'), 'Stop recording').click()
  await microphone.expectOn(0)
  await startRecording(modal, 'Back side')
  await microphone.expectOn(1)
  await page.keyboard.press('Escape')
  await expect(modal).toBeHidden()
  await microphone.expectOn(0)
  await openNewFlashcard(page)
  await expect(voiceButton(modal, 'Front side')).toBeDisabled()
  await expect(voiceButton(modal, 'Back side')).toBeDisabled()

  const editor = await editFromGallery(page, 'Mars')
  await startRecording(editor, 'Front side')
  await button(editor, 'Cancel').click()
  await expect(editor).toBeHidden()
  await microphone.expectOn(0)
  await playAndStop(page, 'Front side', 20)
})

test('should not leave the microphone on when it is allowed too late, or asked for twice', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  const microphone = await watchMicrophone(page)
  await openControlPanel(page)
  const allowFirst = await microphone.hold()
  const modal = await openNewFlashcard(page)
  const group = sideGroup(modal, 'Front side')
  await openVoiceOptions(modal, 'Front side')
  await button(group, 'Record').click()
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()
  await allowFirst()
  await microphone.expectOn(0)

  const allowHidden = await microphone.hold()
  await openNewFlashcard(page)
  await openVoiceOptions(modal, 'Front side')
  await button(group, 'Record').click()
  await button(group, 'Voice options').click()
  await expect(button(group, 'Stop recording')).toBeHidden()
  await allowHidden()
  await microphone.expectOn(0)

  const allowSecond = await microphone.hold()
  await openVoiceOptions(modal, 'Front side')
  await button(group, 'Record').dblclick()
  await allowSecond()
  await button(group, 'Stop recording').click()
  await microphone.expectOn(0)
})

test('should keep what was recorded until the microphone was unplugged', async ({ page, api }) => {
  await createSet(api, 'Planets')
  const microphone = await watchMicrophone(page)
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  const group = sideGroup(modal, 'Front side')
  await startRecording(modal, 'Front side')
  await microphone.unplug()
  await expect(button(group, 'Stop recording')).toBeDisabled()
  await voiceButton(group).click()
  await expectPlaying(page, 'recorded')
})

test('should play one voice at a time, and stop it with a flip, another flashcard or its removal', async ({
  page,
  api,
}) => {
  const names = ['Mars', 'Venus']
  const setId = await createSet(api, 'Planets', { SP: names })
  for (const name of names) {
    await addVoice(api, setId, name, 'Front side', 20)
    await addVoice(api, setId, name, 'Back side', 30)
  }
  const modal = await editFromGallery(page, 'Mars')
  await voiceButton(modal, 'Front side').click()
  await expectPlaying(page, 20)
  await voiceButton(modal, 'Back side').click()
  await expectPlaying(page, 30)
  await removeVoice(modal, 'Back side')
  await expectSilence(page)
  await expect(voiceButton(modal, 'Back side')).toBeDisabled()
  await voiceButton(modal, 'Front side').click()
  await expectPlaying(page, 20)
  await button(modal, 'Cancel').click()
  await expectSilence(page)

  await voiceButton(page, 'Front side').click()
  await expectPlaying(page, 20)
  await flip(page, 'Mars')
  await expectSilence(page)
  await playAndStop(page, 'Back side', 30)
  await voiceButton(page, 'Back side').click()
  await expectPlaying(page, 30)
  await page.keyboard.press('Escape')
  await expectSilence(page)

  await openControlPanel(page)
  await button(page, 'Enter Outer Space').click()
  await voiceButton(page, 'Front side').click()
  await expectPlaying(page, 20)
  await button(page, 'Next').click()
  await expect(button(page, 'Prev')).toBeEnabled()
  await expectSilence(page)
})

test('should play the voices by themselves after a flip and on the next flashcard', async ({
  page,
  api,
}) => {
  const setId = await createSet(api, 'Planets', { SP: ['Mars', 'Venus'] })
  await addVoice(api, setId, 'Mars', 'Front side', 20)
  await addVoice(api, setId, 'Mars', 'Back side', 30)
  await addVoice(api, setId, 'Venus', 'Front side', 10)
  await openFromGallery(page, 'Mars')
  await expect(voiceButton(page, 'Front side')).toBeEnabled()
  await button(page, 'Auto play voice').first().click()
  await flip(page, 'Mars')
  await expectPlaying(page, 30)
  await flip(page, backSideOf('Mars'))
  await expectPlaying(page, 20)
  await page.keyboard.press('Escape')
  await page.getByText('Venus', { exact: true }).click()
  await expectPlaying(page, 10)

  await openControlPanel(page)
  await button(page, 'Enter Outer Space').click()
  await button(page, 'Auto play voice').first().click()
  const first = await page.getByRole('paragraph').first().innerText()
  if (first === 'Mars') {
    await flip(page, 'Mars')
    await expectPlaying(page, 30)
  }
  await button(page, 'Next').click()
  await expectPlaying(page, first === 'Mars' ? 10 : 20)
  await button(page, 'Prev').click()
  await expectPlaying(page, first === 'Mars' ? 20 : 10)
})

test('should repeat the voice until it is turned off', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await addVoice(api, setId, 'Mars', 'Front side', 1)
  await openFromGallery(page, 'Mars')
  await expect(voiceButton(page, 'Front side')).toBeEnabled()
  await button(page, 'Repeat voice').first().click()
  const playedTwice = page.locator('audio').first().evaluate(
    (player) =>
      new Promise<void>((resolve) => {
        let times = 0
        player.addEventListener('ended', () => ++times === 2 && resolve())
      }),
  )
  await voiceButton(page, 'Front side').click()
  await playedTwice
  await expect(button(page, 'Stop the voice')).toBeVisible()
  await button(page, 'Repeat voice').first().click()
  await expect(button(page, 'Stop the voice')).toBeHidden()
  await expectSilence(page)
})

test('should need a text or a picture next to the voice, and not add it to the next flashcard', async ({
  page,
  api,
}) => {
  await createSet(api, 'Planets')
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await button(modal, 'Infinite loop').click()
  await input(modal, 'Back side').fill('The red one')
  await recordVoice(modal, 'Front side')
  await button(modal, 'Create').click()
  await expect(marked(page, 'Front side')).toBeVisible()
  await input(modal, 'Front side').fill('Mars')
  await button(modal, 'Create').click()
  await expect(input(modal, 'Front side')).toHaveValue('')
  await expect(voiceButton(modal, 'Front side')).toBeDisabled()
  await fillSides(modal, 'Venus', 'The bright one')
  await button(modal, 'Create').click()
  await expect(input(modal, 'Front side')).toHaveValue('')
  await button(modal, 'Cancel').click()

  await openFromGallery(page, 'Mars')
  await expect(voiceButton(page, 'Front side')).toBeEnabled()
  await page.keyboard.press('Escape')
  const voices = sentTo(page, '/audio?side=FRONT')
  await page.getByText('Venus', { exact: true }).click()
  await expectShownSide(page, 'Venus')
  await expect(voiceButton(page, 'Front side')).toBeDisabled()
  expect(voices).toEqual([])
})

test('should not take over a slow voice of another flashcard', async ({ page, api }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars', 'Venus'] })
  await addVoice(api, setId, 'Mars', 'Back side', 20)
  const uploads = sentTo(page, '/audio', 'POST')
  const loadVoices = await holdLoading(page, 'audio')
  const modal = await editFromGallery(page, 'Mars')
  await button(modal, 'Cancel').click()
  await expect(modal).toBeHidden()
  await page.keyboard.press('Escape')
  await page.getByText('Venus', { exact: true }).click()
  await openEditor(page)
  await loadVoices()

  await expect(voiceButton(modal, 'Back side')).toBeDisabled()
  await input(modal, 'Front side').fill('Earth')
  await save(modal)
  expect(uploads).toEqual([])
})

test('should not play a voice that was removed in another tab', async ({ page, api, context }) => {
  const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
  await addVoice(api, setId, 'Mars', 'Front side', 20)
  await page.goto('/flashcards-gallery')
  await expect(page.getByText('Mars', { exact: true })).toBeVisible()
  const otherTab = await context.newPage()
  const otherEditor = await editFromGallery(otherTab, 'Mars')
  await removeVoice(otherEditor, 'Front side')
  await save(otherEditor)

  await page.getByText('Mars', { exact: true }).click()
  await expectShownSide(page, 'Mars')
  await expect(voiceButton(page, 'Front side')).toBeDisabled()
  const modal = await openEditor(page)
  await recordVoice(modal, 'Front side')
  await save(modal)
  await voiceButton(page, 'Front side').click()
  await expectPlaying(page, 'recorded')
})

test('should say that the browser cannot record', async ({ page, api }) => {
  await createSet(api, 'Planets')
  await page.addInitScript(() => Reflect.deleteProperty(window, 'MediaRecorder'))
  await openControlPanel(page)
  const modal = await openNewFlashcard(page)
  await button(sideGroup(modal, 'Front side'), 'Voice options').click()
  await expect(modal.getByText('Your browser doesn’t support voice recording')).toBeVisible()
  await expect(button(modal, 'Record')).toHaveCount(0)
})

test.describe('on a phone', () => {
  test.use({
    viewport: { width: 390, height: 844 },
    isMobile: true,
    hasTouch: true,
    userAgent: devices['Pixel 7'].userAgent,
  })

  test('should record and play a voice with taps, and offer no auto play', async ({ page, api }) => {
    await createSet(api, 'Planets', { S1: ['Mars'] })
    const modal = await editFromGallery(page, 'Mars')
    const group = sideGroup(modal, 'Back side')
    await button(group, 'Voice options').tap()
    await button(group, 'Record').tap()
    await expect(group.getByText('00:01')).toBeVisible()
    await button(group, 'Stop recording').tap()
    await voiceButton(group).tap()
    await expectPlaying(page, 'recorded')
    await button(modal, 'Save').tap()
    await expect(modal).toBeHidden()

    await expect(button(page, 'Repeat voice')).toHaveCount(2)
    await expect(button(page, 'Auto play voice')).toHaveCount(0)
    await page.getByText('Mars', { exact: true }).last().tap()
    await voiceButton(page, 'Back side').tap()
    await expectPlaying(page, 'recorded')
  })
})

test.describe('with an error', () => {
  test.use({ allowedErrors: ['status of 400', 'status of 404', 'ERR_FAILED'] })

  test('should keep the old voice when the microphone is forbidden, and record once it is allowed', async ({
    page,
    api,
  }) => {
    const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
    await addVoice(api, setId, 'Mars', 'Front side', 20)
    const microphone = await watchMicrophone(page)
    const modal = await editFromGallery(page, 'Mars')
    await expect(voiceButton(modal, 'Front side')).toBeEnabled()
    await openVoiceOptions(modal, 'Front side')
    await microphone.forbidOnce()
    await button(sideGroup(modal, 'Front side'), 'Record').click()
    await expectToast(page, 'Could not record your voice')
    await playAndStop(page, 'Front side', 20, modal)
    await expect(button(modal, 'Save')).toBeDisabled()

    await recordVoice(modal, 'Front side')
    await save(modal)
    await voiceButton(page, 'Front side').click()
    await expectPlaying(page, 'recorded')
  })

  test('should add the flashcard only when its voice is uploaded', async ({ page, api }) => {
    const sent = sentTo(page, '/audio', 'POST')
    await createSet(api, 'Planets')
    await openControlPanel(page)
    await refuseOnce(page, 'audio', 'BACK')
    const modal = await openNewFlashcard(page)
    await fillSides(modal, 'Mars', 'The red one')
    await recordVoice(modal, 'Front side')
    await recordVoice(modal, 'Back side')
    await button(modal, 'Create').click()
    await expectToast(page, 'Could not upload the audio')
    await expect(button(modal, 'Create')).toBeEnabled()
    await expectWaiting(page, 0)
    expect(sent).toHaveLength(2)

    await removeVoice(modal, 'Front side')
    await button(modal, 'Create').click()
    await expect(modal).toBeHidden()
    await expectWaiting(page, 1)
    expect(sent).toHaveLength(3)
    await openFromGallery(page, 'Mars')
    await expect(voiceButton(page, 'Front side')).toBeDisabled()
    await flip(page, 'Mars')
    await voiceButton(page, 'Back side').click()
    await expectPlaying(page, 'recorded')
  })

  test('should save nothing and keep the old voice when the new one could not be uploaded', async ({
    page,
    api,
  }) => {
    const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
    await addVoice(api, setId, 'Mars', 'Front side', 20)
    const modal = await editFromGallery(page, 'Mars')
    await refuseOnce(page, 'audio', 'FRONT')
    await recordVoice(modal, 'Front side')
    await input(modal, 'Front side').fill('Venus')
    await button(modal, 'Save').click()
    await expectToast(page, 'Could not upload the audio')
    await button(modal, 'Cancel').click()
    await expect(modal).toBeHidden()
    await playAndStop(page, 'Front side', 20)

    await editFromGallery(page, 'Mars')
    await recordVoice(modal, 'Front side')
    await input(modal, 'Front side').fill('Venus')
    await save(modal)
    await openFromGallery(page, 'Venus')
    await voiceButton(page, 'Front side').click()
    await expectPlaying(page, 'recorded')
  })

  test('should save the text when the voice could not be loaded, and keep the voice', async ({
    page,
    api,
  }) => {
    const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
    await addVoice(api, setId, 'Mars', 'Front side', 20)
    await page.route('**/audio?side=*', (route) => route.fulfill({ status: 400, json: {} }))
    await openFromGallery(page, 'Mars')
    await expectToast(page, 'Could not load the flashcard media')
    await expect(voiceButton(page, 'Front side')).toBeDisabled()
    const modal = await openEditor(page)
    await expectToast(page, 'Could not fetch the audio')
    await input(modal, 'Front side').fill('Venus')
    await save(modal)
    await page.unrouteAll()
    await openFromGallery(page, 'Venus')
    await playAndStop(page, 'Front side', 20)
  })

  test('should remove the voice although the answer of the server got lost', async ({
    page,
    api,
  }) => {
    const setId = await createSet(api, 'Planets', { S1: ['Mars'] })
    await addVoice(api, setId, 'Mars', 'Front side', 20)
    const modal = await editFromGallery(page, 'Mars')
    await removeVoice(modal, 'Front side')
    let sent = 0
    await page.route(/\/audio\/\d+$/, async (route) => {
      sent++
      if (sent > 1) return route.fallback()
      await route.fetch()
      await route.abort()
    })
    await save(modal)
    await expect(page.getByText(/^Could not/)).toHaveCount(0)
    expect(sent).toBe(2)
    await openFromGallery(page, 'Mars')
    await expect(voiceButton(page, 'Front side')).toBeDisabled()
  })
})

/** Turns the open flashcard, whose side with this text is shown */
async function flip(page: Page, shownText: string) {
  await page.getByRole('paragraph').filter({ hasText: new RegExp(`^${shownText}$`) }).click()
}

/** Clicks nothing, only checks that this side is the one that could be clicked */
async function expectShownSide(page: Page, text: string) {
  await page
    .getByRole('paragraph')
    .filter({ hasText: new RegExp(`^${text}$`) })
    .click({ trial: true })
}

/** Plays the voice of the open flashcard, or of the one in the editor */
async function playAndStop(page: Page, side: Side, voice: 10 | 20 | 30, modal: Page | Locator = page) {
  await voiceButton(modal, side).click()
  await expectPlaying(page, voice)
  await voiceButton(modal, side).click()
  await expectSilence(page)
}

async function sizeOfVoice(page: Page) {
  return page.locator('audio[src]').evaluate(async (player) => {
    return (await (await fetch((player as HTMLAudioElement).src)).blob()).size
  })
}

/** The lamp of the microphone, which a headless browser doesn't have, and the user who answers to the browser */
async function watchMicrophone(page: Page) {
  await page.addInitScript(() => {
    const { getUserMedia } = MediaDevices.prototype
    window.microphone = { streams: [], allowed: Promise.resolve(), forbidden: false }
    MediaDevices.prototype.getUserMedia = async function (constraints) {
      const { microphone } = window
      if (microphone.forbidden) {
        microphone.forbidden = false
        throw new DOMException('Permission denied', 'NotAllowedError')
      }
      await microphone.allowed
      const stream = await getUserMedia.call(this, constraints)
      microphone.streams.push(stream)
      return stream
    }
  })
  return {
    expectOn: (count: number) =>
      expect
        .poll(() =>
          page.evaluate(
            () =>
              window.microphone.streams.filter((it) =>
                it.getTracks().some(({ readyState }) => readyState === 'live'),
              ).length,
          ),
        )
        .toBe(count),
    unplug: () =>
      page.evaluate(() => window.microphone.streams.at(-1)!.getTracks().forEach((it) => it.stop())),
    forbidOnce: () => page.evaluate(() => void (window.microphone.forbidden = true)),
    /** The user answers only when the returned function is called */
    hold: async () => {
      const before = await page.evaluate(() => window.microphone.streams.length)
      await page.evaluate(() => {
        window.microphone.allowed = new Promise((resolve) => (window.microphone.allow = resolve))
      })
      return async () => {
        await page.evaluate(() => window.microphone.allow?.())
        await expect.poll(() => page.evaluate(() => window.microphone.streams.length)).toBeGreaterThan(before)
      }
    },
  }
}

declare global {
  interface Window {
    microphone: {
      streams: MediaStream[]
      allowed: Promise<void>
      allow?: () => void
      forbidden: boolean
    }
  }
}
