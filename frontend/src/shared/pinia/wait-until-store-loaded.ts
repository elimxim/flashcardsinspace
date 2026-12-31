import { toRef, watch } from 'vue'

/**
 * Waits for a specific property on a Pinia store to become truthy, however long it takes.
 * @param store The Pinia store instance
 * @param property The boolean property to watch (defaults to 'loaded')
 */
export function waitUntilStoreLoaded<T extends object>(
  store: T,
  property: keyof T = 'loaded' as keyof T,
): Promise<void> {
  const propRef = toRef(store, property)
  if (propRef.value) return Promise.resolve()

  return new Promise((resolve) => {
    const unwatch = watch(propRef, (value) => {
      if (value) {
        unwatch()
        resolve()
      }
    })
  })
}
