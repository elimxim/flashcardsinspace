import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'

describe('toast store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  function bake(...titles: string[]) {
    titles.forEach((title) => useSpaceToaster().bakeError({ title, message: '' }))
  }

  function titles() {
    return useSpaceToaster().toasts.map(({ title }) => title)
  }

  it('should put the newest toast on top', () => {
    bake('first', 'second', 'third')

    expect(titles()).toEqual(['third', 'second', 'first'])
  })

  it('should move the same toast to the top as a new one', () => {
    bake('first', 'second')
    const firstId = useSpaceToaster().toasts[1]!.id

    bake('first')

    expect(titles()).toEqual(['first', 'second'])
    expect(useSpaceToaster().toasts[0]!.id).not.toBe(firstId)
  })

  it('should drop the oldest toast when there are too many', () => {
    bake('1', '2', '3', '4', '5')

    expect(titles()).toEqual(['5', '4', '3', '2'])
  })

  it('should dismiss one toast and keep the others', () => {
    bake('first', 'second', 'third')

    useSpaceToaster().dismiss(useSpaceToaster().toasts[1]!.id)

    expect(titles()).toEqual(['third', 'first'])
  })

  it('should not stay paused without toasts', () => {
    bake('first')
    useSpaceToaster().pause()

    useSpaceToaster().dismiss(useSpaceToaster().toasts[0]!.id)

    expect(useSpaceToaster().paused).toBe(false)
  })
})
