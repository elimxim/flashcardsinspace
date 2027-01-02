import { describe, it, expect } from 'vitest'
import * as XLSX from 'xlsx'
import { parseFlashcardsFromFile } from '@/features/flashcards/file/flashcard-file-logic.ts'

function makeCsvFile(content: string): File {
  const bytes = new TextEncoder().encode(content)
  return new File([bytes], 'test.csv', { type: 'text/csv' })
}

describe('parseFlashcardsFromFile', () => {
  it('should parse valid CSV with two columns', async () => {
    const file = makeCsvFile('What is 2+2?,4\nCapital of France?,Paris')

    const result = await parseFlashcardsFromFile(file)

    expect(result).toHaveLength(2)
    expect(result[0]).toEqual({ frontSide: 'What is 2+2?', backSide: '4' })
    expect(result[1]).toEqual({ frontSide: 'Capital of France?', backSide: 'Paris' })
  })

  it('should skip rows with only one column', async () => {
    const file = makeCsvFile('OnlyOneColumn\nfront,back')

    const result = await parseFlashcardsFromFile(file)

    expect(result).toHaveLength(1)
    expect(result[0]).toEqual({ frontSide: 'front', backSide: 'back' })
  })

  it('should skip empty rows', async () => {
    const file = makeCsvFile('front1,back1\n\nfront2,back2')

    const result = await parseFlashcardsFromFile(file)

    expect(result).toHaveLength(2)
  })

  it('should skip rows where front or back is empty after trim', async () => {
    const file = makeCsvFile('  ,back\nfront,  \nfront,back')

    const result = await parseFlashcardsFromFile(file)

    expect(result).toHaveLength(1)
    expect(result[0]).toEqual({ frontSide: 'front', backSide: 'back' })
  })

  it('should trim whitespace from front and back', async () => {
    const file = makeCsvFile('  hello  ,  world  ')

    const result = await parseFlashcardsFromFile(file)

    expect(result).toHaveLength(1)
    expect(result[0]).toEqual({ frontSide: 'hello', backSide: 'world' })
  })

  it('should preserve UTF-8 Cyrillic characters', async () => {
    const file = makeCsvFile('кошка,cat\nсобака,dog')

    const result = await parseFlashcardsFromFile(file)

    expect(result).toHaveLength(2)
    expect(result[0]).toEqual({ frontSide: 'кошка', backSide: 'cat' })
    expect(result[1]).toEqual({ frontSide: 'собака', backSide: 'dog' })
  })
  it('should keep numbers, dates and formulas of a CSV as they are written', async () => {
    const rows = ['007,1/2', '10%,TRUE', '2024-01-05,12:30', '=1+1,1e5', '#N/A,0.10', '<b>,&amp;']

    const result = await parseFlashcardsFromFile(makeCsvFile(rows.join('\n')))

    expect(result.map((it) => `${it.frontSide},${it.backSide}`)).toEqual(rows)
  })

  it.each([
    ['semicolons', 'Hello, you;Hallo\r\nYes, I;Ja'],
    ['tabs', 'Hello, you\tHallo\nYes, I\tJa'],
    ['vertical bars', 'Hello, you|Hallo\nYes, I|Ja'],
    ['quoted commas', '"Hello, you",Hallo\n"Yes, I",Ja'],
    ['commas and a note', '"Hello, you",Hallo,a; b\n"Yes, I",Ja,c; d'],
    ['the separator named by Excel', 'sep=;\nHello, you;Hallo\nYes, I;Ja'],
  ])('should understand %s', async (_, content) => {
    const result = await parseFlashcardsFromFile(makeCsvFile(content))

    expect(result).toEqual([
      { frontSide: 'Hello, you', backSide: 'Hallo' },
      { frontSide: 'Yes, I', backSide: 'Ja' },
    ])
  })

  it.each(['TABLE,x', 'ID;a,x', '{\\rtf,x', '<html>,x', '\n\n<b>,x'])(
    'should not take the CSV %j for a file of another type',
    async (content) => {
      const result = await parseFlashcardsFromFile(makeCsvFile(content))

      expect(result).toEqual([{ frontSide: content.trim().slice(0, -2), backSide: 'x' }])
    },
  )

  it('should refuse a CSV in another encoding', async () => {
    const file = new File([new Uint8Array([0xea, 0xee, 0xf8, 0x2c, 0x63])], 'test.csv')

    await expect(parseFlashcardsFromFile(file)).rejects.toThrow()
  })

  it('should read the numbers of an XLSX as the spreadsheet shows them', async () => {
    const sheet = XLSX.utils.aoa_to_sheet([
      [7, 0.5],
      [45296, 1.25],
    ])
    sheet.A1.z = '000'
    sheet.B1.z = '0%'
    sheet.A2.z = 'yyyy-mm-dd'
    const workbook = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(workbook, sheet, 'Sheet1')
    const file = new File([XLSX.write(workbook, { type: 'array' })], 'test.xlsx')

    const result = await parseFlashcardsFromFile(file)

    expect(result).toEqual([
      { frontSide: '007', backSide: '50%' },
      { frontSide: '2024-01-05', backSide: '1.25' },
    ])
  })
})
