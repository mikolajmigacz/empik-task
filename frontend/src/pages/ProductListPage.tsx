import { Alert, Box, Button, Stack, Typography } from '@mui/material'
import { useQuery } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { fetchProducts } from '../api/products'
import { BulkPanel } from '../components/organisms/BulkPanel'
import { ProductTable } from '../components/organisms/ProductTable'
import { ProductFilters } from '../components/molecules/ProductFilters'
import { ProductPagination } from '../components/molecules/ProductPagination'
import { selectionIsActive, toFilterSnapshot, type BulkSelection } from '../lib/bulkEnqueue'
import { useProductListParams } from '../lib/useProductListParams'

function filterKey(params: ReturnType<typeof useProductListParams>['params']): string {
  const snap = toFilterSnapshot(params)
  return JSON.stringify(snap)
}

export function ProductListPage() {
  const { params, setParams } = useProductListParams()
  const [selection, setSelection] = useState<BulkSelection | null>(null)
  const listFilterKey = filterKey(params)

  useEffect(() => {
    setSelection(null)
  }, [listFilterKey])

  const productsQuery = useQuery({
    queryKey: ['products', params],
    queryFn: () => fetchProducts(params),
  })

  function toggleId(id: string) {
    setSelection((prev) => {
      // filterSnapshot has no exclusions — leave allMatching via Clear or re-select rows
      if (prev?.mode === 'allMatching') {
        return null
      }
      if (!prev) {
        return { mode: 'ids', ids: new Set([id]) }
      }
      const next = new Set(prev.ids)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next.size === 0 ? null : { mode: 'ids', ids: next }
    })
  }

  function selectAllMatching() {
    setSelection({
      mode: 'allMatching',
      filterSnapshot: toFilterSnapshot(params),
    })
  }

  const selectedIds = selection?.mode === 'ids' ? selection.ids : new Set<string>()
  const allMatching = selection?.mode === 'allMatching'

  return (
    <Box component="main">
      <Stack direction="row" sx={{ justifyContent: 'space-between', alignItems: 'baseline', mb: 2 }}>
        <Typography variant="h1">Products</Typography>
      </Stack>

      <ProductFilters params={params} setParams={setParams} />

      <Stack
        direction="row"
        spacing={1.5}
        sx={{ mb: 2, alignItems: 'center', flexWrap: 'wrap' }}
        useFlexGap
      >
        <Button type="button" variant="outlined" size="small" onClick={selectAllMatching}>
          Select all matching filters
        </Button>
        {selectionIsActive(selection) && selection?.mode === 'ids' && (
          <Typography variant="body2" color="text.secondary">
            {selection.ids.size} row(s) checked
          </Typography>
        )}
        {selection?.mode === 'allMatching' && (
          <Typography variant="body2" color="text.secondary">
            All products matching current filters (uncheck a row to clear)
          </Typography>
        )}
      </Stack>

      {selectionIsActive(selection) && selection && (
        <BulkPanel
          selection={selection}
          params={params}
          onClearSelection={() => setSelection(null)}
        />
      )}

      {productsQuery.isLoading && (
        <Typography role="status" sx={{ mt: 2 }}>
          Loading…
        </Typography>
      )}
      {productsQuery.isError && (
        <Alert severity="error" sx={{ mt: 2 }}>
          Failed to load products. Check the API and try again.
        </Alert>
      )}
      {productsQuery.isSuccess && productsQuery.data.content.length === 0 && (
        <Typography role="status" color="text.secondary" sx={{ mt: 2 }}>
          No products match these filters.
        </Typography>
      )}
      {productsQuery.isSuccess && productsQuery.data.content.length > 0 && (
        <>
          <ProductTable
            items={productsQuery.data.content}
            selectedIds={selectedIds}
            allMatching={Boolean(allMatching)}
            onToggleId={toggleId}
          />
          <ProductPagination
            params={params}
            totalElements={productsQuery.data.totalElements}
            setParams={setParams}
          />
        </>
      )}
    </Box>
  )
}
