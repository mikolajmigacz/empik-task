import { useCallback, useMemo } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  mergeListParams,
  parseListParams,
  serializeListParams,
  type ProductListParams,
} from '../api/listParams'

export function useProductListParams() {
  const [searchParams, setSearchParams] = useSearchParams()
  const params = useMemo(() => parseListParams(searchParams), [searchParams])

  const setParams = useCallback(
    (patch: Partial<ProductListParams>) => {
      setSearchParams(
        (prev) => {
          const current = parseListParams(prev)
          const next = mergeListParams(current, patch)
          return serializeListParams(next)
        },
        { replace: true },
      )
    },
    [setSearchParams],
  )

  return { params, setParams }
}
