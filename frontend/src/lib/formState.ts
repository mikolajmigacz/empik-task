import type { EffectiveAttribute } from '../api/categories'
import type {
  AttributeWrite,
  ProductDetail,
  ScalarValue,
} from '../api/products'
import type { FieldValue, FormShell } from './formState.types'

export type { FieldValue, FormShell } from './formState.types'

export function emptyFieldValue(def: EffectiveAttribute): FieldValue {
  switch (def.type) {
    case 'TEXT':
      return { kind: 'text', values: [''] }
    case 'NUMBER':
      return { kind: 'number', values: [''] }
    case 'BOOLEAN':
      return { kind: 'boolean', values: [null] }
    case 'DICTIONARY':
      return { kind: 'dictionary', values: [null] }
  }
}

function scalarToFieldValue(def: EffectiveAttribute, scalars: ScalarValue[]): FieldValue {
  const empty = emptyFieldValue(def)
  if (scalars.length === 0) {
    return empty
  }
  switch (def.type) {
    case 'TEXT':
      return {
        kind: 'text',
        values: scalars.map((s) => s.text ?? ''),
      }
    case 'NUMBER':
      return {
        kind: 'number',
        values: scalars.map((s) => (s.number == null ? '' : String(s.number))),
      }
    case 'BOOLEAN':
      return {
        kind: 'boolean',
        values: scalars.map((s) => (s.boolean == null ? null : Boolean(s.boolean))),
      }
    case 'DICTIONARY':
      return {
        kind: 'dictionary',
        values: scalars.map((s) =>
          s.dictionaryValueId
            ? {
                id: s.dictionaryValueId,
                label: s.dictionaryValue?.trim() || s.dictionaryValueId,
              }
            : null,
        ),
      }
  }
}

export function attrsFromDetail(
  detail: ProductDetail,
  defs: EffectiveAttribute[],
): Record<string, FieldValue> {
  const byId = new Map(detail.attributes.map((a) => [a.attributeDefinitionId, a]))
  const byCode = new Map(
    detail.attributes.filter((a) => a.code).map((a) => [a.code!, a]),
  )
  const out: Record<string, FieldValue> = {}
  for (const def of defs) {
    const match = byId.get(def.id) ?? byCode.get(def.code)
    out[def.id] = match ? scalarToFieldValue(def, match.values) : emptyFieldValue(def)
  }
  return out
}

export function valuesByCode(
  defs: EffectiveAttribute[],
  valuesByDefId: Record<string, FieldValue>,
): Record<string, FieldValue> {
  const out: Record<string, FieldValue> = {}
  for (const def of defs) {
    const value = valuesByDefId[def.id]
    if (value) {
      out[def.code] = value
    }
  }
  return out
}

function compatible(
  prev: FieldValue,
  def: EffectiveAttribute,
  prevDef: EffectiveAttribute | undefined,
): boolean {
  switch (def.type) {
    case 'TEXT':
      return prev.kind === 'text'
    case 'NUMBER':
      return prev.kind === 'number'
    case 'BOOLEAN':
      return prev.kind === 'boolean'
    case 'DICTIONARY':
      return (
        prev.kind === 'dictionary' &&
        prevDef != null &&
        prevDef.dictionaryId != null &&
        prevDef.dictionaryId === def.dictionaryId
      )
  }
}

/** Keep-by-code (+ same type / dictionary) — mirrors backend CategoryAttributeRemapper. */
export function relinkByCode(
  prevByCode: Record<string, FieldValue>,
  oldDefs: EffectiveAttribute[],
  newDefs: EffectiveAttribute[],
): Record<string, FieldValue> {
  const oldByCode = new Map(oldDefs.map((d) => [d.code, d]))
  const out: Record<string, FieldValue> = {}
  for (const def of newDefs) {
    const prev = prevByCode[def.code]
    if (prev && compatible(prev, def, oldByCode.get(def.code))) {
      out[def.id] = prev
    } else {
      out[def.id] = emptyFieldValue(def)
    }
  }
  return out
}

function isFilled(field: FieldValue): boolean {
  switch (field.kind) {
    case 'text':
      return field.values.some((v) => v.trim() !== '')
    case 'number':
      return field.values.some((v) => v.trim() !== '')
    case 'boolean':
      return field.values.some((v) => v !== null)
    case 'dictionary':
      return field.values.some((v) => v != null && v.id !== '')
  }
}

/** Same rule as backend Completeness for required attrs (incl. inherited via effective defs). */
export function missingRequiredCodes(
  defs: EffectiveAttribute[],
  valuesByDefId: Record<string, FieldValue>,
): string[] {
  return defs
    .filter((def) => def.required)
    .filter((def) => !isFilled(valuesByDefId[def.id] ?? emptyFieldValue(def)))
    .map((def) => def.code)
}

function toScalars(field: FieldValue): ScalarValue[] {
  switch (field.kind) {
    case 'text':
      return field.values
        .map((v) => v.trim())
        .filter((v) => v !== '')
        .map((text) => ({ text }))
    case 'number':
      return field.values
        .map((v) => v.trim())
        .filter((v) => v !== '')
        .map((raw) => ({ number: raw }))
    case 'boolean':
      return field.values
        .filter((v): v is boolean => v !== null)
        .map((boolean) => ({ boolean }))
    case 'dictionary':
      return field.values
        .filter((v): v is { id: string; label: string } => v != null && v.id !== '')
        .map((v) => ({ dictionaryValueId: v.id }))
  }
}

export function buildAttributesPayload(
  defs: EffectiveAttribute[],
  valuesByDefId: Record<string, FieldValue>,
): AttributeWrite[] {
  const attributes: AttributeWrite[] = []
  for (const def of defs) {
    const field = valuesByDefId[def.id] ?? emptyFieldValue(def)
    if (!isFilled(field)) {
      continue
    }
    attributes.push({
      attributeDefinitionId: def.id,
      code: def.code,
      values: toScalars(field),
    })
  }
  return attributes
}

export function shellFromDetail(detail: ProductDetail): FormShell {
  return {
    ean: detail.ean,
    name: detail.name,
    categoryId: detail.categoryId,
    status: detail.status,
    version: detail.version,
  }
}

export function emptyShell(): FormShell {
  return {
    ean: '',
    name: '',
    categoryId: '',
    status: 'DRAFT',
    version: null,
  }
}
