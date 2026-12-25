import { GallerySort, isGallerySort } from '@/features/gallery/sort/gallery-sort.ts'

export interface GallerySortSettings {
  sort?: GallerySort
  grouped: boolean
  badges: boolean
}

export function parseGallerySortSettings(
  value: string | undefined,
): GallerySortSettings | undefined {
  if (!value) return undefined
  try {
    const { sort, grouped, badges } = JSON.parse(value) as Partial<GallerySortSettings>
    if (typeof grouped !== 'boolean' || typeof badges !== 'boolean') return undefined
    if (sort && !isGallerySort(sort)) return undefined
    return { sort, grouped, badges }
  } catch {
    return undefined
  }
}
