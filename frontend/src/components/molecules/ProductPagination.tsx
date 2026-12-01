import { Pagination, Stack, Typography } from '@mui/material'
import type { ProductListParams } from '../../api/listParams'

type Props = {
  params: ProductListParams
  totalElements: number
  setParams: (patch: Partial<ProductListParams>) => void
}

export function ProductPagination({ params, totalElements, setParams }: Props) {
  const totalPages = Math.max(1, Math.ceil(totalElements / params.size))
  const page = params.page
  const from = totalElements === 0 ? 0 : page * params.size + 1
  const to = Math.min(totalElements, (page + 1) * params.size)

  return (
    <Stack
      component="nav"
      aria-label="Pagination"
      direction="row"
      useFlexGap
      spacing={2}
      sx={{
        alignItems: 'center',
        justifyContent: 'space-between',
        mt: 2,
        flexWrap: 'wrap',
      }}
    >
      <Typography variant="body2" color="text.secondary">
        {from}–{to} of {totalElements}
      </Typography>
      <Pagination
        color="primary"
        page={page + 1}
        count={totalPages}
        disabled={totalElements === 0}
        onChange={(_, next) => setParams({ page: next - 1 })}
      />
    </Stack>
  )
}
