import { expect, type Locator, type Page } from '@playwright/test'

/** The colors that are easy to tell apart after the compression */
export type Color = 'red' | 'lime' | 'blue'

export interface PictureFile {
  name: string
  mimeType: string
  buffer: Buffer
}

/** Draws a picture of one color. In the same size, a red one and a lime one take equally many bytes in the app. */
export async function pictureFile(
  page: Page,
  color: Color,
  { width = 400, height = 300, mimeType = 'image/png' } = {},
): Promise<PictureFile> {
  const url = await page.evaluate(
    ({ color, width, height, mimeType }) => {
      const canvas = document.createElement('canvas')
      canvas.width = width
      canvas.height = height
      const context = canvas.getContext('2d')!
      context.fillStyle = color
      context.fillRect(0, 0, width, height)
      return canvas.toDataURL(mimeType)
    },
    { color, width, height, mimeType },
  )
  return { name: `${color} picture`, mimeType, buffer: Buffer.from(url.split(',')[1], 'base64') }
}

/** Checks the colors of all these pictures, in this order */
export async function expectColors(pictures: Locator, colors: Color[]) {
  await expect.poll(() => pictures.evaluateAll(readColors)).toEqual(colors)
}

function readColors(images: (HTMLElement | SVGElement)[]) {
  return images.map((image) => {
    const context = document.createElement('canvas').getContext('2d')!
    context.drawImage(image as HTMLImageElement, 0, 0, 1, 1)
    const [red, green, blue] = context.getImageData(0, 0, 1, 1).data.map((it) => (it > 127 ? 1 : 0))
    const names: Record<string, string> = { '100': 'red', '010': 'lime', '001': 'blue' }
    return names[`${red}${green}${blue}`] ?? 'another'
  })
}

/** The pictures on the open flashcard: of the front side, then of the back side */
export function cardPictures(page: Page) {
  return page.getByAltText('Image', { exact: true })
}

/** The picture in full size, of the open flashcard or of a side in the editor */
export function fullPicture(page: Page) {
  return page.getByRole('img', { name: 'Flashcard picture' })
}
