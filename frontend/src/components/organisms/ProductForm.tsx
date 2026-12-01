import { Alert, Box, Button, MenuItem, Stack, TextField, Typography } from '@mui/material'
import type { EffectiveAttribute } from '../../api/categories'
import type { FieldValue, FormShell } from '../../lib/formState'
import { AttributeFields } from './AttributeFields'

type Props = {
  shell: FormShell
  onShellChange: (patch: Partial<FormShell>) => void
  onCategoryChange: (categoryId: string) => void
  categoryOptions: { id: string; label: string }[]
  defs: EffectiveAttribute[]
  valuesByDefId: Record<string, FieldValue>
  onAttributeChange: (defId: string, next: FieldValue) => void
  attributesLoading: boolean
  attributesError: boolean
  attributesReady: boolean
  formError: string | null
  incompleteCodes: string[]
  saving: boolean
  onSubmit: () => void
}

export function ProductForm({
  shell,
  onShellChange,
  onCategoryChange,
  categoryOptions,
  defs,
  valuesByDefId,
  onAttributeChange,
  attributesLoading,
  attributesError,
  attributesReady,
  formError,
  incompleteCodes,
  saving,
  onSubmit,
}: Props) {
  return (
    <Box
      component="form"
      onSubmit={(e) => {
        e.preventDefault()
        onSubmit()
      }}
    >
      <Stack spacing={3}>
        <Stack spacing={2}>
          <Typography variant="h2">Basics</Typography>
          <TextField
            label="EAN"
            name="ean"
            value={shell.ean}
            onChange={(e) => onShellChange({ ean: e.target.value })}
            required
            fullWidth
            size="small"
            slotProps={{ htmlInput: { 'aria-label': 'EAN' } }}
          />
          <TextField
            label="Name"
            name="name"
            value={shell.name}
            onChange={(e) => onShellChange({ name: e.target.value })}
            required
            fullWidth
            size="small"
            slotProps={{ htmlInput: { 'aria-label': 'Name' } }}
          />
          <TextField
            select
            label="Category"
            name="categoryId"
            value={shell.categoryId}
            onChange={(e) => onCategoryChange(e.target.value)}
            required
            fullWidth
            size="small"
            slotProps={{
              htmlInput: { 'aria-label': 'Category' },
              inputLabel: { shrink: true },
            }}
          >
            <MenuItem value="">Select category…</MenuItem>
            {categoryOptions.map((opt) => (
              <MenuItem key={opt.id} value={opt.id}>
                {opt.label}
              </MenuItem>
            ))}
          </TextField>
          <TextField
            select
            label="Status"
            name="status"
            value={shell.status}
            onChange={(e) => onShellChange({ status: e.target.value as FormShell['status'] })}
            fullWidth
            size="small"
            slotProps={{
              htmlInput: { 'aria-label': 'Status' },
              inputLabel: { shrink: true },
            }}
          >
            <MenuItem value="DRAFT">Draft</MenuItem>
            <MenuItem value="ACTIVE">Active</MenuItem>
          </TextField>
        </Stack>

        {shell.categoryId && attributesLoading && (
          <Typography role="status">Loading attributes…</Typography>
        )}
        {shell.categoryId && attributesError && (
          <Alert severity="error">Failed to load effective attributes.</Alert>
        )}
        {shell.categoryId && attributesReady && (
          <AttributeFields defs={defs} valuesByDefId={valuesByDefId} onChange={onAttributeChange} />
        )}

        {formError && <Alert severity="error">{formError}</Alert>}
        {incompleteCodes.length > 0 && (
          <Alert severity="warning" role="alert">
            <ul style={{ margin: 0, paddingLeft: '1.25rem' }}>
              {incompleteCodes.map((code) => (
                <li key={code}>Missing required: {code}</li>
              ))}
            </ul>
          </Alert>
        )}

        <Box>
          <Button type="submit" variant="contained" disabled={saving || !shell.categoryId}>
            {saving ? 'Saving…' : 'Save'}
          </Button>
        </Box>
      </Stack>
    </Box>
  )
}
