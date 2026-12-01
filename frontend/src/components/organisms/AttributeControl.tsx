import { Button, MenuItem, Stack, TextField } from '@mui/material'
import type { EffectiveAttribute } from '../../api/categories'
import { DictCombobox } from '../molecules/DictCombobox'
import { emptyFieldValue, type FieldValue } from '../../lib/formState'

type Props = {
  def: EffectiveAttribute
  field: FieldValue
  onChange: (next: FieldValue) => void
}

export function AttributeControl({ def, field, onChange }: Props) {
  const multi = def.multiValue

  function setAt(index: number, raw: string | boolean | null | { id: string; label: string }) {
    if (field.kind === 'text' && typeof raw === 'string') {
      const values = [...field.values]
      values[index] = raw
      onChange({ kind: 'text', values })
    } else if (field.kind === 'number' && typeof raw === 'string') {
      const values = [...field.values]
      values[index] = raw
      onChange({ kind: 'number', values })
    } else if (field.kind === 'boolean' && (typeof raw === 'boolean' || raw === null)) {
      const values = [...field.values]
      values[index] = raw
      onChange({ kind: 'boolean', values })
    } else if (field.kind === 'dictionary' && (raw === null || typeof raw === 'object')) {
      const values = [...field.values]
      values[index] = raw
      onChange({ kind: 'dictionary', values })
    }
  }

  function addRow() {
    switch (field.kind) {
      case 'text':
        onChange({ kind: 'text', values: [...field.values, ''] })
        break
      case 'number':
        onChange({ kind: 'number', values: [...field.values, ''] })
        break
      case 'boolean':
        onChange({ kind: 'boolean', values: [...field.values, null] })
        break
      case 'dictionary':
        onChange({ kind: 'dictionary', values: [...field.values, null] })
        break
    }
  }

  function removeRow(index: number) {
    if (field.values.length <= 1) {
      onChange(emptyFieldValue(def))
      return
    }
    onChange({ ...field, values: field.values.filter((_, i) => i !== index) } as FieldValue)
  }

  return (
    <Stack spacing={1}>
      {field.values.map((_, index) => (
        <Stack key={index} direction="row" spacing={1} sx={{ alignItems: 'center' }}>
          {field.kind === 'text' && (
            <TextField
              size="small"
              fullWidth
              slotProps={{
                htmlInput: { 'aria-label': `${def.name} value ${index + 1}` },
              }}
              value={field.values[index]}
              onChange={(e) => setAt(index, e.target.value)}
            />
          )}
          {field.kind === 'number' && (
            <TextField
              size="small"
              fullWidth
              type="number"
              slotProps={{
                htmlInput: { 'aria-label': `${def.name} value ${index + 1}` },
              }}
              value={field.values[index]}
              onChange={(e) => setAt(index, e.target.value)}
            />
          )}
          {field.kind === 'boolean' && (
            <TextField
              select
              size="small"
              fullWidth
              slotProps={{
                htmlInput: { 'aria-label': `${def.name} value ${index + 1}` },
              }}
              value={
                field.values[index] === null ? '' : field.values[index] ? 'true' : 'false'
              }
              onChange={(e) => {
                const v = e.target.value
                setAt(index, v === '' ? null : v === 'true')
              }}
            >
              <MenuItem value="">—</MenuItem>
              <MenuItem value="true">Yes</MenuItem>
              <MenuItem value="false">No</MenuItem>
            </TextField>
          )}
          {field.kind === 'dictionary' && def.dictionaryId && (
            <DictCombobox
              dictionaryId={def.dictionaryId}
              value={field.values[index]}
              onChange={(next) => setAt(index, next)}
              id={`${def.id}-${index}`}
            />
          )}
          {multi && (
            <Button type="button" size="small" onClick={() => removeRow(index)}>
              Remove
            </Button>
          )}
        </Stack>
      ))}
      {multi && (
        <Button type="button" size="small" onClick={addRow} sx={{ alignSelf: 'flex-start' }}>
          Add value
        </Button>
      )}
    </Stack>
  )
}
