import { useEffect, useRef, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import {
  fetchCategoryTree,
  fetchEffectiveAttributes,
  flattenCategoryOptions,
  type EffectiveAttribute,
} from '../api/categories'
import { ApiError } from '../api/http'
import {
  createProduct,
  fetchProduct,
  updateProduct,
  type ProductDetail,
  type ProductWriteBody,
} from '../api/products'
import {
  attrsFromDetail,
  buildAttributesPayload,
  emptyFieldValue,
  emptyShell,
  missingRequiredCodes,
  relinkByCode,
  shellFromDetail,
  valuesByCode,
  type FieldValue,
  type FormShell,
} from './formState'

function emptyValues(defs: EffectiveAttribute[]): Record<string, FieldValue> {
  return Object.fromEntries(defs.map((d) => [d.id, emptyFieldValue(d)]))
}

export function useProductForm(mode: 'create' | 'edit', productId?: string) {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [shell, setShell] = useState<FormShell>(emptyShell())
  const [valuesByDefId, setValuesByDefId] = useState<Record<string, FieldValue>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [incompleteCodes, setIncompleteCodes] = useState<string[]>([])
  const [conflict, setConflict] = useState<ProductDetail | null>(null)

  const hydratedProductId = useRef<string | null>(null)
  const boundDefsKey = useRef<string>('')
  const pendingRelink = useRef<{
    byCode: Record<string, FieldValue>
    oldDefs: EffectiveAttribute[]
  } | null>(null)
  const detailForBind = useRef<ProductDetail | null>(null)
  const overwriteVersionRef = useRef<number | null>(null)
  const [bindGeneration, setBindGeneration] = useState(0)

  const productQuery = useQuery({
    queryKey: ['product', productId],
    queryFn: () => fetchProduct(productId!),
    enabled: mode === 'edit' && Boolean(productId),
  })

  const treeQuery = useQuery({
    queryKey: ['categories', 'tree'],
    queryFn: fetchCategoryTree,
  })

  const categoryOptions = treeQuery.data ? flattenCategoryOptions(treeQuery.data) : []

  const effectiveQuery = useQuery({
    queryKey: ['effective-attributes', shell.categoryId],
    queryFn: () => fetchEffectiveAttributes(shell.categoryId),
    enabled: Boolean(shell.categoryId),
  })

  const defs = effectiveQuery.data ?? []

  useEffect(() => {
    if (mode !== 'edit' || !productQuery.data) {
      return
    }
    if (hydratedProductId.current === productQuery.data.id) {
      return
    }
    hydratedProductId.current = productQuery.data.id
    detailForBind.current = productQuery.data
    boundDefsKey.current = ''
    pendingRelink.current = null
    setShell(shellFromDetail(productQuery.data))
  }, [mode, productQuery.data])

  useEffect(() => {
    if (!effectiveQuery.data || !shell.categoryId) {
      return
    }
    const defsKey = `${shell.categoryId}:${effectiveQuery.data.map((d) => d.id).join(',')}`
    if (boundDefsKey.current === defsKey) {
      return
    }

    if (pendingRelink.current) {
      setValuesByDefId(
        relinkByCode(pendingRelink.current.byCode, pendingRelink.current.oldDefs, effectiveQuery.data),
      )
      pendingRelink.current = null
      detailForBind.current = null
    } else if (
      detailForBind.current &&
      detailForBind.current.categoryId === shell.categoryId
    ) {
      setValuesByDefId(attrsFromDetail(detailForBind.current, effectiveQuery.data))
      detailForBind.current = null
    } else {
      setValuesByDefId(emptyValues(effectiveQuery.data))
    }

    boundDefsKey.current = defsKey
  }, [effectiveQuery.data, shell.categoryId, bindGeneration])

  function handleCategoryChange(nextCategoryId: string) {
    if (nextCategoryId === shell.categoryId) {
      return
    }
    pendingRelink.current = { byCode: valuesByCode(defs, valuesByDefId), oldDefs: defs }
    boundDefsKey.current = ''
    setShell((s) => ({ ...s, categoryId: nextCategoryId }))
  }

  function applyDetail(detail: ProductDetail) {
    hydratedProductId.current = detail.id
    detailForBind.current = detail
    boundDefsKey.current = ''
    pendingRelink.current = null
    queryClient.setQueryData(['product', detail.id], detail)
    setShell(shellFromDetail(detail))
    setBindGeneration((n) => n + 1)
  }

  const saveMutation = useMutation({
    mutationFn: async () => {
      if (shell.status === 'ACTIVE') {
        const missing = missingRequiredCodes(defs, valuesByDefId)
        if (missing.length > 0) {
          throw new ApiError('Product cannot be ACTIVE: missing required attributes', 422, {
            code: 'ACTIVE_INCOMPLETE',
            fields: missing.map((name) => ({
              name,
              code: 'REQUIRED',
              message: 'Required attribute missing or empty',
            })),
          })
        }
      }
      const body: ProductWriteBody = {
        ean: shell.ean.trim(),
        name: shell.name.trim(),
        categoryId: shell.categoryId,
        status: shell.status,
        attributes: buildAttributesPayload(defs, valuesByDefId),
      }
      if (mode === 'edit') {
        const version = overwriteVersionRef.current ?? shell.version
        overwriteVersionRef.current = null
        if (version == null || !productId) {
          throw new Error('Missing version for update')
        }
        return updateProduct(productId, { ...body, version })
      }
      return createProduct(body)
    },
    onSuccess: async (detail) => {
      setFormError(null)
      setIncompleteCodes([])
      setConflict(null)
      await queryClient.invalidateQueries({ queryKey: ['products'] })
      queryClient.setQueryData(['product', detail.id], detail)
      if (mode === 'create') {
        navigate(`/products/${detail.id}`)
      } else {
        applyDetail(detail)
      }
    },
    onError: (err) => {
      if (err instanceof ApiError && err.code === 'ACTIVE_INCOMPLETE') {
        setIncompleteCodes(err.fields.map((f) => f.name))
        setFormError(err.message)
        return
      }
      if (err instanceof ApiError && err.code === 'OPTIMISTIC_LOCK' && err.current) {
        setConflict(err.current as ProductDetail)
        return
      }
      setIncompleteCodes([])
      setFormError(err instanceof Error ? err.message : 'Save failed')
    },
  })

  function clearFormFeedback() {
    setFormError(null)
    setIncompleteCodes([])
  }

  function overwriteWithServerVersion() {
    if (!conflict) {
      return
    }
    overwriteVersionRef.current = conflict.version
    setShell((s) => ({ ...s, version: conflict.version }))
    queryClient.setQueryData(['product', conflict.id], conflict)
    setConflict(null)
    clearFormFeedback()
    saveMutation.mutate()
  }

  return {
    shell,
    setShell,
    valuesByDefId,
    setValuesByDefId,
    formError,
    incompleteCodes,
    conflict,
    setConflict,
    productQuery,
    categoryOptions,
    defs,
    effectiveQuery,
    handleCategoryChange,
    applyDetail,
    overwriteWithServerVersion,
    saveMutation,
    clearFormFeedback,
  }
}
