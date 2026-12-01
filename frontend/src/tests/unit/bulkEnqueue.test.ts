import { describe, expect, it } from 'vitest'
import { DEFAULT_LIST_PARAMS, type ProductListParams } from '../../api/listParams'
import { buildBulkEnqueueBody, toFilterSnapshot } from '../../lib/bulkEnqueue'

const fixtureParams: ProductListParams = {
  ...DEFAULT_LIST_PARAMS,
  q: 'widget',
  categoryId: 'cat-1',
  status: 'DRAFT',
  attrId: 'attr-1',
  dictValueId: 'dv-1',
  sort: 'name',
  order: 'asc',
  page: 2,
  size: 50,
}

describe('toFilterSnapshot', () => {
  it('maps filter keys and omits page/size', () => {
    const snapshot = toFilterSnapshot(fixtureParams)
    expect(snapshot).toEqual({
      q: 'widget',
      categoryId: 'cat-1',
      status: 'DRAFT',
      attrId: 'attr-1',
      dictValueId: 'dv-1',
      sort: 'name',
      order: 'asc',
    })
    expect(snapshot).not.toHaveProperty('page')
    expect(snapshot).not.toHaveProperty('size')
  })

  it('omits incomplete attr/dict pair', () => {
    const snapshot = toFilterSnapshot({ ...fixtureParams, dictValueId: '' })
    expect(snapshot.attrId).toBeUndefined()
    expect(snapshot.dictValueId).toBeUndefined()
  })
})

describe('buildBulkEnqueueBody', () => {
  it('builds productIds XOR body from ids selection', () => {
    const body = buildBulkEnqueueBody({
      selection: { mode: 'ids', ids: new Set(['p1', 'p2']) },
      attributeDefinitionId: 'attr-dict',
      dictionaryValueId: 'dv-9',
    })
    expect(body).toEqual({
      productIds: ['p1', 'p2'],
      attributeDefinitionId: 'attr-dict',
      dictionaryValueId: 'dv-9',
    })
    expect(body.filterSnapshot).toBeUndefined()
  })

  it('builds filterSnapshot XOR body from allMatching', () => {
    const filterSnapshot = toFilterSnapshot(fixtureParams)
    const body = buildBulkEnqueueBody({
      selection: { mode: 'allMatching', filterSnapshot },
      attributeDefinitionId: 'attr-dict',
      dictionaryValueId: 'dv-9',
    })
    expect(body.productIds).toBeUndefined()
    expect(body.filterSnapshot).toEqual(filterSnapshot)
    expect(body.attributeDefinitionId).toBe('attr-dict')
    expect(body.dictionaryValueId).toBe('dv-9')
  })

  it('rejects empty productIds', () => {
    expect(() =>
      buildBulkEnqueueBody({
        selection: { mode: 'ids', ids: new Set() },
        attributeDefinitionId: 'attr-dict',
        dictionaryValueId: 'dv-9',
      }),
    ).toThrow(/empty/)
  })
})
