import {
  Checkbox,
  Chip,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Paper,
} from '@mui/material'
import { useNavigate } from 'react-router-dom'
import type { ProductListItem } from '../../api/products'
import { formatDateTime, formatStatusLabel } from '../../lib/labels'

type Props = {
  items: ProductListItem[]
  selectedIds: ReadonlySet<string>
  allMatching: boolean
  onToggleId: (id: string) => void
}

export function ProductTable({ items, selectedIds, allMatching, onToggleId }: Props) {
  const navigate = useNavigate()

  return (
    <TableContainer component={Paper}>
      <Table size="small" aria-label="Products">
        <TableHead>
          <TableRow>
            <TableCell padding="checkbox">
              <span className="sr-only">Select</span>
            </TableCell>
            <TableCell>Name</TableCell>
            <TableCell>EAN</TableCell>
            <TableCell>Category</TableCell>
            <TableCell>Status</TableCell>
            <TableCell>Completeness</TableCell>
            <TableCell>Updated</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {items.map((item) => {
            const checked = allMatching || selectedIds.has(item.id)
            return (
              <TableRow
                key={item.id}
                hover
                tabIndex={0}
                sx={{ cursor: 'pointer' }}
                onClick={() => navigate(`/products/${item.id}`)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault()
                    navigate(`/products/${item.id}`)
                  }
                }}
              >
                <TableCell padding="checkbox" onClick={(e) => e.stopPropagation()}>
                  <Checkbox
                    checked={checked}
                    slotProps={{ input: { 'aria-label': `Select ${item.name}` } }}
                    onChange={() => onToggleId(item.id)}
                  />
                </TableCell>
                <TableCell>{item.name}</TableCell>
                <TableCell>{item.ean}</TableCell>
                <TableCell>{item.categoryPathLabel}</TableCell>
                <TableCell>
                  <Chip
                    size="small"
                    label={formatStatusLabel(item.status)}
                    color={item.status === 'ACTIVE' ? 'success' : 'default'}
                    variant={item.status === 'ACTIVE' ? 'filled' : 'outlined'}
                  />
                </TableCell>
                <TableCell>
                  {item.completenessFilled}/{item.completenessTotal}
                </TableCell>
                <TableCell>{formatDateTime(item.updatedAt)}</TableCell>
              </TableRow>
            )
          })}
        </TableBody>
      </Table>
    </TableContainer>
  )
}
