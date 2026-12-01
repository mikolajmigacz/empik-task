import type { BulkFilterSnapshot, BulkJobEnqueueBody } from '../api/bulkJobs'
import type { ProductListParams } from '../api/listParams'

export type BulkSelection =
  | { mode: 'ids'; ids: ReadonlySet<string> }
  | { mode: 'allMatching'; filterSnapshot: BulkFilterSnapshot }

export function toFilterSnapshot(params: ProductListParams): BulkFilterSnapshot {
  const pairComplete = Boolean(params.attrId && params.dictValueId)
  const snapshot: BulkFilterSnapshot = {}
  if (params.q) snapshot.q = params.q
  if (params.categoryId) snapshot.categoryId = params.categoryId
  if (params.status) snapshot.status = params.status
  if (pairComplete) {
    snapshot.attrId = params.attrId
    snapshot.dictValueId = params.dictValueId
  }
  if (params.sort) snapshot.sort = params.sort
  if (params.order) snapshot.order = params.order
  return snapshot
}

export function buildBulkEnqueueBody(input: {
  selection: BulkSelection
  attributeDefinitionId: string
  dictionaryValueId: string
}): BulkJobEnqueueBody {
  const { selection, attributeDefinitionId, dictionaryValueId } = input
  if (!attributeDefinitionId || !dictionaryValueId) {
    throw new Error('attributeDefinitionId and dictionaryValueId are required')
  }

  if (selection.mode === 'ids') {
    if (selection.ids.size === 0) {
      throw new Error('productIds must not be empty')
    }
    return {
      productIds: [...selection.ids],
      attributeDefinitionId,
      dictionaryValueId,
    }
  }

  return {
    filterSnapshot: selection.filterSnapshot,
    attributeDefinitionId,
    dictionaryValueId,
  }
}

export function selectionIsActive(selection: BulkSelection | null): boolean {
  if (!selection) return false
  if (selection.mode === 'allMatching') return true
  return selection.ids.size > 0
}
