import {
  Alert,
  Box,
  Link as MuiLink,
  Stack,
  Typography,
} from '@mui/material'
import { Link } from 'react-router-dom'
import { ConflictDialog } from '../components/molecules/ConflictDialog'
import { ProductForm } from '../components/organisms/ProductForm'
import { useProductForm } from '../lib/useProductForm'

type Props = {
  mode: 'create' | 'edit'
  productId?: string
}

export function ProductFormPage({ mode, productId }: Props) {
  const form = useProductForm(mode, productId)

  if (mode === 'edit' && form.productQuery.isLoading) {
    return <Typography role="status">Loading product…</Typography>
  }

  if (mode === 'edit' && form.productQuery.isError) {
    return (
      <Stack spacing={2}>
        <Alert severity="error">Failed to load product.</Alert>
        <MuiLink component={Link} to="/products">
          Back to list
        </MuiLink>
      </Stack>
    )
  }

  return (
    <Box component="main" sx={{ maxWidth: 720 }}>
      <Stack
        direction="row"
        sx={{ justifyContent: 'space-between', alignItems: 'baseline', mb: 3 }}
      >
        <Typography variant="h1">{mode === 'create' ? 'New product' : 'Edit product'}</Typography>
        <MuiLink component={Link} to="/products" underline="hover">
          Back to list
        </MuiLink>
      </Stack>

      <ProductForm
        shell={form.shell}
        onShellChange={(patch) => form.setShell((s) => ({ ...s, ...patch }))}
        onCategoryChange={form.handleCategoryChange}
        categoryOptions={form.categoryOptions}
        defs={form.defs}
        valuesByDefId={form.valuesByDefId}
        onAttributeChange={(defId, next) =>
          form.setValuesByDefId((prev) => ({ ...prev, [defId]: next }))
        }
        attributesLoading={form.effectiveQuery.isLoading}
        attributesError={form.effectiveQuery.isError}
        attributesReady={form.effectiveQuery.isSuccess}
        formError={form.formError}
        incompleteCodes={form.incompleteCodes}
        saving={form.saveMutation.isPending}
        onSubmit={() => {
          form.clearFormFeedback()
          form.saveMutation.mutate()
        }}
      />

      {form.conflict && (
        <ConflictDialog
          current={form.conflict}
          onCancel={() => form.setConflict(null)}
          onReload={() => {
            const current = form.conflict!
            form.setConflict(null)
            form.applyDetail(current)
            form.queryClient.setQueryData(['product', current.id], current)
          }}
          onOverwrite={form.overwriteWithServerVersion}
        />
      )}
    </Box>
  )
}
