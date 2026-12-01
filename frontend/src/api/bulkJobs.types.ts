export type BulkJobState = 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED'

export type BulkFilterSnapshot = {
  q?: string
  categoryId?: string
  status?: 'DRAFT' | 'ACTIVE'
  attrId?: string
  dictValueId?: string
  sort?: string
  order?: string
}

export type BulkJobEnqueueBody = {
  productIds?: string[]
  filterSnapshot?: BulkFilterSnapshot
  attributeDefinitionId: string
  dictionaryValueId: string
}

export type BulkJobEnqueueResponse = {
  id: string
  state: BulkJobState
}

export type BulkJobErrorSample = {
  productId: string
  errorCode: string
}

export type BulkJobStatus = {
  id: string
  state: BulkJobState
  processed: number
  succeeded: number
  failed: number
  totalEstimate: number | null
  errorSample: BulkJobErrorSample[]
  createdAt: string
  startedAt: string | null
  finishedAt: string | null
}
