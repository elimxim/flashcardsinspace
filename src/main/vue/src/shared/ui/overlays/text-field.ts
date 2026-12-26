const TEXTLESS_INPUT_TYPES = new Set([
  'button',
  'checkbox',
  'color',
  'file',
  'image',
  'radio',
  'range',
  'reset',
  'submit',
])

export function isTextField(target: EventTarget | null): boolean {
  if (!target) return false
  const { tagName, type, isContentEditable } = target as HTMLInputElement
  if (tagName === 'INPUT') return !TEXTLESS_INPUT_TYPES.has(type)
  return tagName === 'TEXTAREA' || isContentEditable
}
