import { describe, expect, it } from 'vitest'
import type { EffectiveAttribute } from '../../api/categories'
import type { ProductDetail } from '../../api/products'
import { attrsFromDetail, buildAttributesPayload, type FieldValue } from '../../lib/formState'

const defs: EffectiveAttribute[] = [
  {
    id: 't1',
    code: 'title',
    name: 'Title',
    type: 'TEXT',
    required: true,
    multiValue: false,
    dictionaryId: null,
    ownerCategoryId: 'c1',
  },
  {
    id: 'b1',
    code: 'featured',
    name: 'Featured',
    type: 'BOOLEAN',
    required: false,
    multiValue: false,
    dictionaryId: null,
    ownerCategoryId: 'c1',
  },
  {
    id: 'n1',
    code: 'weight',
    name: 'Weight',
    type: 'NUMBER',
    required: false,
    multiValue: false,
    dictionaryId: null,
    ownerCategoryId: 'c1',
  },
]

describe('buildAttributesPayload', () => {
  it('always returns an array and omits empty text', () => {
    const values: Record<string, FieldValue> = {
      t1: { kind: 'text', values: ['  '] },
      b1: { kind: 'boolean', values: [null] },
      n1: { kind: 'number', values: [''] },
    }
    expect(buildAttributesPayload(defs, values)).toEqual([])
  })

  it('includes boolean false as filled', () => {
    const values: Record<string, FieldValue> = {
      t1: { kind: 'text', values: ['Hello'] },
      b1: { kind: 'boolean', values: [false] },
      n1: { kind: 'number', values: [''] },
    }
    const payload = buildAttributesPayload(defs, values)
    expect(payload).toEqual([
      { attributeDefinitionId: 't1', code: 'title', values: [{ text: 'Hello' }] },
      { attributeDefinitionId: 'b1', code: 'featured', values: [{ boolean: false }] },
    ])
  })
})

describe('attrsFromDetail', () => {
  it('uses dictionaryValue label instead of raw id', () => {
    const dictDef: EffectiveAttribute = {
      id: 'd1',
      code: 'publisher',
      name: 'Wydawnictwo',
      type: 'DICTIONARY',
      required: true,
      multiValue: false,
      dictionaryId: 'dict-1',
      ownerCategoryId: 'c1',
    }
    const detail = {
      id: 'p1',
      ean: '1',
      name: 'Book',
      categoryId: 'c1',
      categoryPathLabel: 'Root',
      status: 'DRAFT',
      completenessFilled: 1,
      completenessTotal: 1,
      updatedAt: '2026-01-01T00:00:00Z',
      version: 1,
      attributes: [
        {
          attributeDefinitionId: 'd1',
          code: 'publisher',
          values: [
            {
              dictionaryValueId: 'dv-uuid',
              dictionaryValue: 'Znak',
            },
          ],
        },
      ],
    } satisfies ProductDetail

    const fields = attrsFromDetail(detail, [dictDef])
    expect(fields.d1).toEqual({
      kind: 'dictionary',
      values: [{ id: 'dv-uuid', label: 'Znak' }],
    })
  })
})
