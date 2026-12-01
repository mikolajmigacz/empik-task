import { describe, expect, it } from 'vitest'
import {
  DEFAULT_LIST_PARAMS,
  mergeListParams,
  parseListParams,
  toApiQuery,
} from '../../api/listParams'

describe('listParams', () => {
  it('parses URL search params with defaults', () => {
    const params = parseListParams(new URLSearchParams('q=abc&status=ACTIVE&page=2'))
    expect(params.q).toBe('abc')
    expect(params.status).toBe('ACTIVE')
    expect(params.page).toBe(2)
    expect(params.sort).toBe('updatedAt')
    expect(params.order).toBe('desc')
  })

  it('omits incomplete attr/dict pair from API query', () => {
    const query = toApiQuery({
      ...DEFAULT_LIST_PARAMS,
      attrId: 'attr-1',
      dictValueId: '',
    })
    expect(query.attrId).toBeUndefined()
    expect(query.dictValueId).toBeUndefined()
  })

  it('includes attr/dict pair when both set', () => {
    const query = toApiQuery({
      ...DEFAULT_LIST_PARAMS,
      attrId: 'attr-1',
      dictValueId: 'val-1',
    })
    expect(query.attrId).toBe('attr-1')
    expect(query.dictValueId).toBe('val-1')
  })

  it('clears dictValueId when attrId changes', () => {
    const next = mergeListParams(
      { ...DEFAULT_LIST_PARAMS, attrId: 'a', dictValueId: 'v', page: 3 },
      { attrId: 'b' },
    )
    expect(next.attrId).toBe('b')
    expect(next.dictValueId).toBe('')
    expect(next.page).toBe(0)
  })
})
