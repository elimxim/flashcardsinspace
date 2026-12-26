import { describe, expect, it } from 'vitest'
import { isTextField } from '@/shared/ui/overlays/text-field.ts'

function element(properties: Partial<HTMLInputElement>): EventTarget {
  return properties as EventTarget
}

describe('isTextField', () => {
  it.each(['text', 'number', 'time', 'search', 'email', 'password'])(
    'should be true for a %s input',
    (type) => {
      expect(isTextField(element({ tagName: 'INPUT', type }))).toBe(true)
    },
  )

  it.each(['range', 'checkbox', 'radio', 'button', 'file'])(
    'should be false for a %s input',
    (type) => {
      expect(isTextField(element({ tagName: 'INPUT', type }))).toBe(false)
    },
  )

  it('should be true for a textarea and editable content', () => {
    expect(isTextField(element({ tagName: 'TEXTAREA' }))).toBe(true)
    expect(isTextField(element({ tagName: 'DIV', isContentEditable: true }))).toBe(true)
  })

  it('should be false for anything else', () => {
    expect(isTextField(element({ tagName: 'BUTTON', type: 'button', isContentEditable: false }))).toBe(false)
    expect(isTextField(element({ tagName: 'DIV', isContentEditable: false }))).toBe(false)
    expect(isTextField(null)).toBe(false)
  })
})
