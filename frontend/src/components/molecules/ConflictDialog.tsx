import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  Typography,
} from '@mui/material'
import type { ProductDetail } from '../../api/products'
import { formatStatusLabel } from '../../lib/labels'

type Props = {
  current: ProductDetail
  onReload: () => void
  onOverwrite: () => void
  onCancel: () => void
}

export function ConflictDialog({ current, onReload, onOverwrite, onCancel }: Props) {
  return (
    <Dialog open aria-labelledby="conflict-title" onClose={onCancel}>
      <DialogTitle id="conflict-title">Product was modified</DialogTitle>
      <DialogContent>
        <Typography sx={{ mb: 2 }}>
          Someone else saved this product (version {current.version}). Reload their data, or
          overwrite with your local edits using their version.
        </Typography>
        <Stack spacing={1} component="dl" sx={{ m: 0 }}>
          <div>
            <Typography component="dt" variant="body2" color="text.secondary">
              Name
            </Typography>
            <Typography component="dd" sx={{ m: 0 }}>
              {current.name}
            </Typography>
          </div>
          <div>
            <Typography component="dt" variant="body2" color="text.secondary">
              EAN
            </Typography>
            <Typography component="dd" sx={{ m: 0 }}>
              {current.ean}
            </Typography>
          </div>
          <div>
            <Typography component="dt" variant="body2" color="text.secondary">
              Status
            </Typography>
            <Typography component="dd" sx={{ m: 0 }}>
              {formatStatusLabel(current.status)}
            </Typography>
          </div>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onCancel}>Cancel</Button>
        <Button onClick={onReload}>Reload</Button>
        <Button variant="contained" onClick={onOverwrite}>
          Overwrite
        </Button>
      </DialogActions>
    </Dialog>
  )
}
