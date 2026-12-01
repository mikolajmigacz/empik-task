import type { ProductListParams, ProductStatusFilter, SortField, SortOrder } from './listParams.types'

export type { ProductListParams, ProductStatusFilter, SortField, SortOrder } from './listParams.types'

export const DEFAULT_LIST_PARAMS: ProductListParams = {
  q: '',
  categoryId: '',
  status: '',
  attrId: '',
  dictValueId: '',
  sort: 'updatedAt',
  order: 'desc',
  page: 0,
  size: 20,
}

const FILTER_KEYS: (keyof ProductListParams)[] = [
  'q',
  'categoryId',
  'status',
  'attrId',
  'dictValueId',
  'sort',
  'order',
  'size',
]

function parseStatus(raw: string | null): ProductStatusFilter {
  if (raw === 'DRAFT' || raw === 'ACTIVE') return raw
  return ''
}

function parseSort(raw: string | null): SortField {
  return raw === 'name' ? 'name' : 'updatedAt'
}

function parseOrder(raw: string | null): SortOrder {
  return raw === 'asc' ? 'asc' : 'desc'
}

function parseNonNegInt(raw: string | null, fallback: number): number {
  if (raw == null || raw === '') return fallback
  const n = Number.parseInt(raw, 10)
  return Number.isFinite(n) && n >= 0 ? n : fallback
}

function parseSize(raw: string | null): number {
  const n = parseNonNegInt(raw, DEFAULT_LIST_PARAMS.size)
  if (n < 1) return DEFAULT_LIST_PARAMS.size
  return Math.min(n, 100)
}

export function parseListParams(searchParams: URLSearchParams): ProductListParams {
  return {
    q: searchParams.get('q')?.trim() ?? '',
    categoryId: searchParams.get('categoryId') ?? '',
    status: parseStatus(searchParams.get('status')),
    attrId: searchParams.get('attrId') ?? '',
    dictValueId: searchParams.get('dictValueId') ?? '',
    sort: parseSort(searchParams.get('sort')),
    order: parseOrder(searchParams.get('order')),
    page: parseNonNegInt(searchParams.get('page'), 0),
    size: parseSize(searchParams.get('size')),
  }
}

export function serializeListParams(params: ProductListParams): URLSearchParams {
  const out = new URLSearchParams()
  if (params.q) out.set('q', params.q)
  if (params.categoryId) out.set('categoryId', params.categoryId)
  if (params.status) out.set('status', params.status)
  if (params.attrId) out.set('attrId', params.attrId)
  if (params.dictValueId) out.set('dictValueId', params.dictValueId)
  if (params.sort !== DEFAULT_LIST_PARAMS.sort) out.set('sort', params.sort)
  if (params.order !== DEFAULT_LIST_PARAMS.order) out.set('order', params.order)
  if (params.page !== DEFAULT_LIST_PARAMS.page) out.set('page', String(params.page))
  if (params.size !== DEFAULT_LIST_PARAMS.size) out.set('size', String(params.size))
  return out
}

/** Query string for GET /api/products — attr/dict only as a complete pair. */
export function toApiQuery(params: ProductListParams): Record<string, string | undefined> {
  const pairComplete = Boolean(params.attrId && params.dictValueId)
  return {
    q: params.q || undefined,
    categoryId: params.categoryId || undefined,
    status: params.status || undefined,
    attrId: pairComplete ? params.attrId : undefined,
    dictValueId: pairComplete ? params.dictValueId : undefined,
    sort: params.sort,
    order: params.order,
    page: String(params.page),
    size: String(params.size),
  }
}

export function mergeListParams(
  current: ProductListParams,
  patch: Partial<ProductListParams>,
): ProductListParams {
  const next: ProductListParams = { ...current, ...patch }

  if ('attrId' in patch && patch.attrId !== current.attrId) {
    next.dictValueId = 'dictValueId' in patch ? (patch.dictValueId ?? '') : ''
  }

  const filterChanged = FILTER_KEYS.some(
    (key) => key in patch && patch[key] !== current[key],
  )
  if (filterChanged && !('page' in patch)) {
    next.page = 0
  }

  return next
}
