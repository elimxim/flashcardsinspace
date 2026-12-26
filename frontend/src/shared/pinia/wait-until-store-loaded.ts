import { toRef, watch } from 'vue'

/**
 * Waits for a specific property on a Pinia store to become truthy.
 * @param store The Pinia store instance
 * @param property The boolean property to watch (defaults to 'loaded')
 * @param timeout The timeout in milliseconds (defaults to 10000)
 */
export function waitUntilStoreLoaded<T extends object>(
  store: T,
  property: keyof T = 'loaded' as keyof T,
  timeout: number = 10000,
): Promise<void> {
  const propRef = toRef(store, property)
  if (propRef.value) return Promise.resolve()

  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => {
      unwatch()
      reject(new Error(`Store property ${String(property)} timed out after ${timeout}ms`))
    }, timeout)

    const unwatch = watch(
      propRef,
      (value) => {
        if (value) {
          if (timer) clearTimeout(timer)
          unwatch()
          resolve()
        }
      },
      { immediate: true },
    )
  })
}
