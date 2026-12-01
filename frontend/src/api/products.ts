import { apiGet, apiSend } from './http'
import type { ProductListParams } from './listParams'
import { toApiQuery } from './listParams'
import type {
  ProductDetail,
  ProductListResponse,
  ProductWriteBody,
} from './products.types'

export type {
  AttributeResponse,
  AttributeWrite,
  ProductDetail,
  ProductListItem,
  ProductListResponse,
  ProductStatus,
  ProductWriteBody,
  ScalarValue,
} from './products.types'

export function fetchProducts(params: ProductListParams): Promise<ProductListResponse> {
  return apiGet<ProductListResponse>('/api/products', toApiQuery(params))
}

export function fetchProduct(id: string): Promise<ProductDetail> {
  return apiGet<ProductDetail>(`/api/products/${id}`)
}

export function createProduct(body: ProductWriteBody): Promise<ProductDetail> {
  return apiSend<ProductDetail>('POST', '/api/products', body)
}

export function updateProduct(id: string, body: ProductWriteBody): Promise<ProductDetail> {
  return apiSend<ProductDetail>('PUT', `/api/products/${id}`, body)
}
