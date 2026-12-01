import {
  Alert,
  Box,
  Button,
  LinearProgress,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { useMutation, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { ApiError } from '../../api/http'
import { createBulkJob, type BulkJobStatus } from '../../api/bulkJobs'
import {
  fetchCategoryTree,
  fetchEffectiveAttributes,
  firstRootCategoryId,
} from '../../api/categories'
import type { ProductListParams } from '../../api/listParams'
import { DictCombobox } from '../molecules/DictCombobox'
import { buildBulkEnqueueBody, type BulkSelection } from '../../lib/bulkEnqueue'
import { useBulkJobPoll } from '../../lib/useBulkJobPoll'

type Props = {
  selection: BulkSelection
  params: ProductListParams
  onClearSelection: () => void
}

export function BulkPanel({ selection, params, onClearSelection }: Props) {
  const [attrId, setAttrId] = useState('')
  const [dictValue, setDictValue] = useState<{ id: string; label: string } | null>(null)
  const [jobId, setJobId] = useState<string | null>(null)
  const [enqueueError, setEnqueueError] = useState<string | null>(null)

  const treeQuery = useQuery({
    queryKey: ['categories', 'tree'],
    queryFn: fetchCategoryTree,
  })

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
  const selectedAttr = dictionaryAttrs.find((attr) => attr.id === attrId)
  const dictionaryId = selectedAttr?.dictionaryId ?? undefined

  const jobQuery = useBulkJobPoll(jobId)

  const enqueueMutation = useMutation({
    mutationFn: () =>
      createBulkJob(
        buildBulkEnqueueBody({
          selection,
          attributeDefinitionId: attrId,
          dictionaryValueId: dictValue!.id,
        }),
      ),
    onSuccess: (res) => {
      setEnqueueError(null)
      setJobId(res.id)
    },
    onError: (err) => {
      setEnqueueError(err instanceof ApiError ? err.message : 'Failed to start bulk job')
    },
  })

  const canSubmit = Boolean(attrId && dictValue && !enqueueMutation.isPending && !jobId)

  function resetJob() {
    setJobId(null)
    setEnqueueError(null)
  }

  return (
    <Paper
      component="section"
      aria-label="Bulk dictionary update"
      sx={{ p: 2, mb: 2, borderColor: 'primary.main', borderWidth: 1 }}
    >
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        spacing={1.5}
        sx={{ justifyContent: 'space-between', alignItems: { sm: 'center' }, mb: 2 }}
      >
        <SelectionLabel selection={selection} />
        <Button type="button" size="small" variant="text" onClick={onClearSelection}>
          Clear selection
        </Button>
      </Stack>

      {!jobId && (
        <Box
          sx={{
            display: 'grid',
            gap: 1.5,
            alignItems: 'start',
            gridTemplateColumns: {
              xs: '1fr',
              sm: 'minmax(0, 1fr) minmax(0, 1fr) auto',
            },
          }}
        >
          <TextField
            select
            label="Dictionary attribute"
            value={attrId}
            onChange={(e) => {
              setAttrId(e.target.value)
              setDictValue(null)
            }}
            fullWidth
            slotProps={{ inputLabel: { shrink: true } }}
          >
            <MenuItem value="">Select…</MenuItem>
            {dictionaryAttrs.map((attr) => (
              <MenuItem key={attr.id} value={attr.id}>
                {attr.name}
              </MenuItem>
            ))}
          </TextField>

          {dictionaryId ? (
            <DictCombobox
              dictionaryId={dictionaryId}
              value={dictValue}
              onChange={setDictValue}
              label="Value"
            />
          ) : (
            <TextField
              label="Value"
              value=""
              disabled
              placeholder="Pick attribute first"
              fullWidth
              slotProps={{ inputLabel: { shrink: true } }}
            />
          )}

          <Button
            type="button"
            variant="contained"
            disabled={!canSubmit}
            onClick={() => enqueueMutation.mutate()}
            sx={{ height: 40, justifySelf: { sm: 'start' }, mt: { sm: 0.25 } }}
          >
            {enqueueMutation.isPending ? 'Starting…' : 'Start bulk update'}
          </Button>
        </Box>
      )}

      {enqueueError && (
        <Alert severity="error" sx={{ mt: 2 }}>
          {enqueueError}
        </Alert>
      )}

      {jobId && (
        <BulkJobProgress
          jobId={jobId}
          status={jobQuery.data}
          isLoading={jobQuery.isLoading}
          isError={jobQuery.isError}
          onDismiss={resetJob}
        />
      )}
    </Paper>
  )
}

function SelectionLabel({ selection }: { selection: BulkSelection }) {
  if (selection.mode === 'allMatching') {
    return (
      <Typography role="status" sx={{ fontWeight: 600 }}>
        All products matching current filters
      </Typography>
    )
  }
  return (
    <Typography role="status" sx={{ fontWeight: 600 }}>
      {selection.ids.size} selected
    </Typography>
  )
}

function BulkJobProgress({
  jobId,
  status,
  isLoading,
  isError,
  onDismiss,
}: {
  jobId: string
  status: BulkJobStatus | undefined
  isLoading: boolean
  isError: boolean
  onDismiss: () => void
}) {
  const terminal = status?.state === 'COMPLETED' || status?.state === 'FAILED'
  const progress =
    status && status.totalEstimate && status.totalEstimate > 0
      ? Math.min(100, Math.round((status.processed / status.totalEstimate) * 100))
      : undefined

  return (
    <Stack spacing={1.5} aria-live="polite">
      <Typography>
        Job <Box component="code">{jobId}</Box> —{' '}
        {status?.state ?? (isLoading ? 'Loading…' : '…')}
      </Typography>
      {!terminal && (
        <LinearProgress variant={progress == null ? 'indeterminate' : 'determinate'} value={progress} />
      )}
      {isError && <Alert severity="error">Failed to load job status</Alert>}
      {status && (
        <Typography variant="body2" color="text.secondary">
          processed {status.processed} · succeeded {status.succeeded} · failed {status.failed}
          {status.totalEstimate != null ? ` · estimate ${status.totalEstimate}` : ''}
        </Typography>
      )}
      {terminal && status && (
        <Box>
          <Typography variant="h2" sx={{ mb: 1 }}>
            Summary
          </Typography>
          <Typography sx={{ mb: 1 }}>
            {status.state}: {status.succeeded} succeeded, {status.failed} failed
          </Typography>
          {status.errorSample.length > 0 && (
            <ul>
              {status.errorSample.map((err) => (
                <li key={`${err.productId}-${err.errorCode}`}>
                  {err.productId}: {err.errorCode}
                </li>
              ))}
            </ul>
          )}
          <Button type="button" variant="outlined" onClick={onDismiss}>
            Done
          </Button>
        </Box>
      )}
    </Stack>
  )
}
