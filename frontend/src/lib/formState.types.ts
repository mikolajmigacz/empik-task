import type { ProductStatus } from '../api/products'

export type FieldValue =
  | { kind: 'text'; values: string[] }
  | { kind: 'number'; values: string[] }
  | { kind: 'boolean'; values: Array<boolean | null> }
  | { kind: 'dictionary'; values: Array<{ id: string; label: string } | null> }

export type FormShell = {
  ean: string
  name: string
  categoryId: string
  status: ProductStatus
  version: number | null
}
