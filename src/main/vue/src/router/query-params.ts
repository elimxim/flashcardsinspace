export function parseNumber(value?: unknown): number | undefined {
  if (value === undefined || value === null) return undefined
  return Number(value)
}

export function parseNumberList(value?: unknown): number[] {
  if (typeof value !== 'string') return []
  return value
    .split(',')
    .map(Number)
    .filter((n) => Number.isInteger(n) && n > 0)
}
