import type { ProductStatus } from '../api/products'
import type { SortField, SortOrder } from '../api/listParams'

export type SortOptionKey = `${SortField}:${SortOrder}`

export const SORT_OPTIONS: { value: SortOptionKey; label: string }[] = [
  { value: 'updatedAt:desc', label: 'Last modified · newest first' },
  { value: 'updatedAt:asc', label: 'Last modified · oldest first' },
  { value: 'name:asc', label: 'Name · A–Z' },
  { value: 'name:desc', label: 'Name · Z–A' },
]

export function sortOptionKey(sort: SortField, order: SortOrder): SortOptionKey {
  return `${sort}:${order}`
}

export function parseSortOption(value: string): { sort: SortField; order: SortOrder } {
  const [sort, order] = value.split(':') as [SortField, SortOrder]
  if ((sort === 'name' || sort === 'updatedAt') && (order === 'asc' || order === 'desc')) {
    return { sort, order }
  }
  return { sort: 'updatedAt', order: 'desc' }
}

export function formatStatusLabel(status: ProductStatus | string): string {
  if (status === 'DRAFT') return 'Draft'
  if (status === 'ACTIVE') return 'Active'
  return status
}

export function formatDateTime(iso: string): string {
  try {
    return new Intl.DateTimeFormat('en-GB', {
      dateStyle: 'medium',
      timeStyle: 'short',
    }).format(new Date(iso))
  } catch {
    return iso
  }
}
