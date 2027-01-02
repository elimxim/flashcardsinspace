import { type APIRequestContext, expect, type Locator, type Page } from '@playwright/test'
import { type Side, sideGroup } from './card-editor.ts'
import { button } from './ui.ts'

/** For `test.use` at the top of a spec that records: the browser beeps into a microphone of its own */
export const FAKE_MICROPHONE = {
  launchOptions: {
    args: ['--use-fake-device-for-media-stream', '--use-fake-ui-for-media-stream'],
  },
}

/**
 * Voices are told apart by their length: recorded ones are short, the others take these seconds.
 * That's longer than a test waits, so a voice that has to stop can't just come to its end.
 */
type Voice = 'recorded' | 10 | 20 | 30

/** Gives a side a voice without the UI */
export async function addVoice(
  request: APIRequestContext,
  setId: number,
  frontSide: string,
  side: Side,
  seconds: number,
  size?: number,
) {
  const url = `/api/flashcard-sets/${setId}/flashcards`
  const { content } = (await (await request.get(url)).json()) as {
    content: { id: number; frontSide: string }[]
  }
  const { id } = content.find((it) => it.frontSide === frontSide)!
  const response = await request.post(`${url}/${id}/audio`, {
    multipart: {
      side: side === 'Front side' ? 'FRONT' : 'BACK',
      file: { name: 'voice.wav', mimeType: 'audio/wav', buffer: silence(seconds, size) },
    },
  })
  await expect(response).toBeOK()
}

/** A WAV file with one byte per sample */
function silence(seconds: number, size = 44 + seconds * 8_000) {
  const samples = size - 44
  const rate = Math.round(samples / seconds)
  const header = Buffer.alloc(44)
  header.write('RIFF', 0)
  header.writeUInt32LE(size - 8, 4)
  header.write('WAVEfmt ', 8)
  header.writeUInt32LE(16, 16)
  header.writeUInt16LE(1, 20)
  header.writeUInt16LE(1, 22)
  header.writeUInt32LE(rate, 24)
  header.writeUInt32LE(rate, 28)
  header.writeUInt16LE(1, 32)
  header.writeUInt16LE(8, 34)
  header.write('data', 36)
  header.writeUInt32LE(samples, 40)
  return Buffer.concat([header, Buffer.alloc(samples, 128)])
}

export async function recordVoice(modal: Locator, side: Side) {
  const group = sideGroup(modal, side)
  await startRecording(modal, side)
  await button(group, 'Stop recording').click()
  await expect(button(group, 'Play the voice')).toBeEnabled()
}

/** Starts it and waits until there is something to hear */
export async function startRecording(modal: Locator, side: Side) {
  const group = sideGroup(modal, side)
  await openVoiceOptions(modal, side)
  await button(group, 'Record').click()
  await expect(button(group, 'Pause recording')).toBeVisible()
  await expect(group.getByText('00:01')).toBeVisible()
}

export async function removeVoice(modal: Locator, side: Side) {
  await openVoiceOptions(modal, side)
  await button(sideGroup(modal, side), 'Remove the voice').click()
}

/** They stay open after a recording */
export async function openVoiceOptions(modal: Locator, side: Side) {
  const group = sideGroup(modal, side)
  if (await button(group, 'Stop recording').isVisible()) return
  await button(group, 'Voice options').click()
}

/** The button that plays and stops the voice: of a side in the editor, or of the open flashcard */
export function voiceButton(parent: Page | Locator, side?: Side) {
  const buttons = parent.getByRole('button', { name: /^(Play|Stop) the voice$/ })
  return side ? buttons.nth(side === 'Front side' ? 0 : 1) : buttons
}

/** Checks what can be heard now */
export async function expectPlaying(page: Page, voice: Voice) {
  await expect.poll(() => playingVoices(page)).toEqual([voice])
}

export async function expectSilence(page: Page) {
  await expect.poll(() => playingVoices(page)).toEqual([])
}

function playingVoices(page: Page) {
  return page.locator('audio').evaluateAll((players) =>
    (players as HTMLAudioElement[])
      .filter(({ paused }) => !paused)
      .map(({ duration }) => (duration < 3 ? 'recorded' : Math.round(duration))),
  )
}
