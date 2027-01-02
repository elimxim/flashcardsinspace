import * as XLSX from 'xlsx'
import type { Flashcard, FlashcardContent } from '@/features/flashcards/flashcard-model.ts'

const CSV_SEPARATORS = [',', ';', '\t', '|']

export async function parseFlashcardsFromFile(file: File): Promise<FlashcardContent[]> {
  const data = await file.arrayBuffer()
  const rows = isCsvFile(file.name)
    ? parseCsv(new TextDecoder('utf-8', { fatal: true }).decode(data))
    : parseRows(XLSX.read(data, { type: 'array' }))
  return rows
    .map(([front, back]) => ({ frontSide: front?.trim() ?? '', backSide: back?.trim() ?? '' }))
    .filter(({ frontSide, backSide }) => frontSide && backSide)
}

export function isSupportedFile(filename: string): boolean {
  return isCsvFile(filename) || filename.toLowerCase().endsWith('.xlsx')
}

export function downloadFlashcardsAsCsv(flashcards: Flashcard[], filename: string): void {
  // the quotes keep a separator of another kind in a text from being taken for the real one
  const options: XLSX.WritingOptions & XLSX.Sheet2CSVOpts = { forceQuotes: true }
  XLSX.writeFile(toWorkbook(flashcards), `${filename}.csv`, options)
}

export function downloadFlashcardsAsXlsx(flashcards: Flashcard[], filename: string): void {
  // without the table of shared strings a text like "&amp;" is read back as "&"
  XLSX.writeFile(toWorkbook(flashcards), `${filename}.xlsx`, { bookSST: true })
}

function isCsvFile(filename: string): boolean {
  return filename.toLowerCase().endsWith('.csv')
}

/** Spreadsheets in some countries separate by semicolons, so the separator that fits best is taken */
function parseCsv(text: string): string[][] {
  const parsed = CSV_SEPARATORS.map((separator) => {
    // with the first line given, the library neither guesses the separator nor the file type
    const rows = parseRows(XLSX.read(`sep=${separator}\n${text}`, { type: 'string', raw: true }))
    return { rows, ...fitOf(rows) }
  })
  return parsed.reduce((best, it) => {
    const better = it.alike - best.alike || best.spaces - it.spaces || best.columns - it.columns
    return better > 0 ? it : best
  }).rows
}

/**
 * The real separator splits most rows into equally many columns,
 * and has no space after it, unlike a comma in a text.
 */
function fitOf(rows: string[][]): { alike: number; columns: number; spaces: number } {
  const counts = new Map<number, number>()
  for (const { length } of rows) {
    if (length > 1) counts.set(length, (counts.get(length) ?? 0) + 1)
  }
  const alike = Math.max(0, ...counts.values())
  const columns = Math.min(...[...counts.keys()].filter((it) => counts.get(it) === alike))
  const spaces = rows.flatMap((row) => row.slice(1)).filter((it) => it?.startsWith(' ')).length
  return { alike, columns, spaces }
}

/** The texts as a spreadsheet shows them: 007 and 50%, not 7 and 0.5 */
function parseRows(workbook: XLSX.WorkBook): string[][] {
  const sheet = workbook.Sheets[workbook.SheetNames[0]]
  return XLSX.utils.sheet_to_json(sheet, { header: 1, raw: false })
}

function toWorkbook(flashcards: Flashcard[]): XLSX.WorkBook {
  const rows = flashcards.map((f) => [f.frontSide ?? '', f.backSide ?? ''])
  const workbook = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(workbook, XLSX.utils.aoa_to_sheet(rows), 'Flashcards')
  return workbook
}
