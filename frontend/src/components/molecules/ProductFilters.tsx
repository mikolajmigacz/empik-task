import { Autocomplete, Box, MenuItem, TextField } from '@mui/material'
import { useEffect, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import {
  fetchCategoryTree,
  fetchEffectiveAttributes,
  firstRootCategoryId,
  flattenCategoryOptions,
} from '../../api/categories'
import { searchDictionaryValues } from '../../api/dictionaries'
import type { ProductListParams, ProductStatusFilter } from '../../api/listParams'
import { SORT_OPTIONS, parseSortOption, sortOptionKey } from '../../lib/labels'

type Props = {
  params: ProductListParams
  setParams: (patch: Partial<ProductListParams>) => void
}

const fieldSx = { width: '100%', minWidth: 0 }
const shrinkLabel = { inputLabel: { shrink: true } } as const

export function ProductFilters({ params, setParams }: Props) {
  const [qDraft, setQDraft] = useState(params.q)
  const [qFromUrl, setQFromUrl] = useState(params.q)
  const [dictInput, setDictInput] = useState('')

  if (params.q !== qFromUrl) {
    setQFromUrl(params.q)
    setQDraft(params.q)
  }

  useEffect(() => {
    const handle = window.setTimeout(() => {
      if (qDraft !== params.q) {
        setParams({ q: qDraft })
      }
    }, 300)
    return () => window.clearTimeout(handle)
  }, [qDraft, params.q, setParams])

  const treeQuery = useQuery({
    queryKey: ['categories', 'tree'],
    queryFn: fetchCategoryTree,
  })

  const categoryOptions = treeQuery.data ? flattenCategoryOptions(treeQuery.data) : []
  const discoveryCategoryId =
    params.categoryId || (treeQuery.data ? firstRootCategoryId(treeQuery.data) : undefined)

  const effectiveQuery = useQuery({
    queryKey: ['categories', discoveryCategoryId, 'effective-attributes'],
    queryFn: () => fetchEffectiveAttributes(discoveryCategoryId!),
    enabled: Boolean(discoveryCategoryId),
  })

  const dictionaryAttrs = (effectiveQuery.data ?? []).filter(
    (attr) => attr.type === 'DICTIONARY' && attr.dictionaryId,
  )
  const selectedAttr = dictionaryAttrs.find((attr) => attr.id === params.attrId)
  const dictionaryId = selectedAttr?.dictionaryId ?? undefined

  const dictValuesQuery = useQuery({
    queryKey: ['dictionaries', dictionaryId, 'values', dictInput],
    queryFn: () => searchDictionaryValues(dictionaryId!, dictInput),
    enabled: Boolean(dictionaryId),
  })

  const dictOptions = dictValuesQuery.data?.content ?? []
  const selectedDict =
    dictOptions.find((v) => v.id === params.dictValueId) ??
    (params.dictValueId
      ? { id: params.dictValueId, value: dictInput || params.dictValueId }
      : null)

  return (
    <Box
      component="section"
      aria-label="Product filters"
      sx={{
        mb: 2,
        display: 'grid',
        columnGap: 2,
        rowGap: 2.5,
        alignItems: 'stretch',
        gridTemplateColumns: {
          xs: '1fr',
          sm: 'repeat(2, minmax(0, 1fr))',
          md: 'repeat(4, minmax(0, 1fr))',
        },
      }}
    >
      <TextField
        label="Search"
        type="search"
        value={qDraft}
        onChange={(e) => setQDraft(e.target.value)}
        placeholder="EAN or name"
        slotProps={shrinkLabel}
        sx={fieldSx}
      />

      <TextField
        select
        label="Category"
        value={params.categoryId}
        onChange={(e) => setParams({ categoryId: e.target.value })}
        slotProps={shrinkLabel}
        sx={fieldSx}
      >
        <MenuItem value="">All</MenuItem>
        {categoryOptions.map((opt) => (
          <MenuItem key={opt.id} value={opt.id}>
            {opt.label}
          </MenuItem>
        ))}
      </TextField>

      <TextField
        select
        label="Status"
        value={params.status}
        onChange={(e) => setParams({ status: e.target.value as ProductStatusFilter })}
        slotProps={shrinkLabel}
        sx={fieldSx}
      >
        <MenuItem value="">All</MenuItem>
        <MenuItem value="DRAFT">Draft</MenuItem>
        <MenuItem value="ACTIVE">Active</MenuItem>
      </TextField>

      <TextField
        select
        label="Dictionary attribute"
        value={params.attrId}
        onChange={(e) => {
          setDictInput('')
          setParams({ attrId: e.target.value })
        }}
        disabled={!discoveryCategoryId || effectiveQuery.isLoading}
        slotProps={shrinkLabel}
        sx={fieldSx}
      >
        <MenuItem value="">None</MenuItem>
        {dictionaryAttrs.map((attr) => (
          <MenuItem key={attr.id} value={attr.id}>
            {attr.name}
          </MenuItem>
        ))}
      </TextField>

      <Autocomplete
        sx={fieldSx}
        options={dictOptions}
        loading={dictValuesQuery.isFetching}
        disabled={!dictionaryId}
        filterOptions={(x) => x}
        getOptionLabel={(opt) => opt.value}
        isOptionEqualToValue={(a, b) => a.id === b.id}
        value={selectedDict}
        inputValue={dictInput}
        onInputChange={(_, next) => setDictInput(next)}
        onChange={(_, next) => {
          if (!next) {
            setParams({ dictValueId: '' })
            setDictInput('')
            return
          }
          setParams({ attrId: params.attrId, dictValueId: next.id })
          setDictInput(next.value)
        }}
        renderInput={(fieldProps) => (
          <TextField
            {...fieldProps}
            label="Dictionary value"
            placeholder={dictionaryId ? 'Type to search…' : 'Pick attribute first'}
            slotProps={{
              ...fieldProps.slotProps,
              inputLabel: { ...fieldProps.slotProps?.inputLabel, shrink: true },
            }}
          />
        )}
      />

      <TextField
        select
        label="Sort"
        value={sortOptionKey(params.sort, params.order)}
        onChange={(e) => setParams(parseSortOption(e.target.value))}
        slotProps={shrinkLabel}
        sx={fieldSx}
      >
        {SORT_OPTIONS.map((opt) => (
          <MenuItem key={opt.value} value={opt.value}>
            {opt.label}
          </MenuItem>
        ))}
      </TextField>

      <TextField
        select
        label="Page size"
        value={String(params.size)}
        onChange={(e) => setParams({ size: Number(e.target.value) })}
        slotProps={shrinkLabel}
        sx={fieldSx}
      >
        <MenuItem value="20">20</MenuItem>
        <MenuItem value="50">50</MenuItem>
        <MenuItem value="100">100</MenuItem>
      </TextField>
    </Box>
  )
}
