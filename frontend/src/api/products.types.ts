export type ProductStatus = 'DRAFT' | 'ACTIVE'

export type ProductListItem = {
  id: string
  ean: string
  name: string
  categoryId: string
  categoryPathLabel: string
  status: ProductStatus
  completenessFilled: number
  completenessTotal: number
  updatedAt: string
  version: number
}

export type ProductListResponse = {
  content: ProductListItem[]
  page: number
  size: number
  totalElements: number
}

export type ScalarValue = {
  text?: string | null
  number?: number | string | null
  boolean?: boolean | null
  dictionaryValueId?: string | null
  /** Read-only label from API; ignored on write. */
  dictionaryValue?: string | null
}

export type AttributeWrite = {
  attributeDefinitionId: string
  code?: string | null
  values: ScalarValue[]
}

export type AttributeResponse = {
  attributeDefinitionId: string
  code: string | null
  values: ScalarValue[]
}

export type ProductDetail = {
  id: string
  ean: string
  name: string
  categoryId: string
  categoryPathLabel: string
  status: ProductStatus
  completenessFilled: number
  completenessTotal: number
  updatedAt: string
  version: number
  attributes: AttributeResponse[]
}

export type ProductWriteBody = {
  ean: string
  name: string
  categoryId: string
  status: ProductStatus
  version?: number
  attributes: AttributeWrite[]
}
