import { apiGet, apiSend } from '../api/http'

export type DictionaryValue = {
  id: string
  value: string
}

export type DictionaryValuePage = {
  content: DictionaryValue[]
  page: number
  size: number
  totalElements: number
}

export function searchDictionaryValues(
  dictionaryId: string,
  q: string,
): Promise<DictionaryValuePage> {
  return apiGet<DictionaryValuePage>(`/api/dictionaries/${dictionaryId}/values`, {
    q: q || undefined,
    page: '0',
    size: '20',
  })
}

export function createDictionaryValue(
  dictionaryId: string,
  value: string,
): Promise<DictionaryValue> {
  return apiSend<DictionaryValue>('POST', `/api/dictionaries/${dictionaryId}/values`, { value })
}
