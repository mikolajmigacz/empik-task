export type ProductStatusFilter = 'DRAFT' | 'ACTIVE' | ''

export type SortField = 'name' | 'updatedAt'
export type SortOrder = 'asc' | 'desc'

export type ProductListParams = {
  q: string
  categoryId: string
  status: ProductStatusFilter
  attrId: string
  dictValueId: string
  sort: SortField
  order: SortOrder
  page: number
  size: number
}
