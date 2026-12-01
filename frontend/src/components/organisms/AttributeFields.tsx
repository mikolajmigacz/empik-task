import { Box, Stack, Typography } from '@mui/material'
import type { EffectiveAttribute } from '../../api/categories'
import { emptyFieldValue, type FieldValue } from '../../lib/formState'
import { AttributeControl } from './AttributeControl'

type Props = {
  defs: EffectiveAttribute[]
  valuesByDefId: Record<string, FieldValue>
  onChange: (defId: string, next: FieldValue) => void
}

export function AttributeFields({ defs, valuesByDefId, onChange }: Props) {
  if (defs.length === 0) {
    return <Typography role="status">No attributes for this category.</Typography>
  }

  return (
    <Stack component="fieldset" spacing={2} sx={{ border: 0, m: 0, p: 0, minWidth: 0 }}>
      <Typography component="legend" variant="h2" sx={{ px: 0 }}>
        Attributes
      </Typography>
      {defs.map((def) => {
        const field = valuesByDefId[def.id] ?? emptyFieldValue(def)
        return (
          <Box key={def.id} data-attr-code={def.code} data-attr-type={def.type}>
            <Stack
              direction="row"
              sx={{ justifyContent: 'space-between', alignItems: 'baseline', mb: 0.75 }}
            >
              <Typography variant="body2" sx={{ fontWeight: 600 }}>
                {def.name}
                {def.required ? ' *' : ''}
              </Typography>
              <Typography variant="body2" color="text.secondary">
                {def.type}
                {def.multiValue ? ' · multi' : ''}
              </Typography>
            </Stack>
            <AttributeControl def={def} field={field} onChange={(next) => onChange(def.id, next)} />
          </Box>
        )
      })}
    </Stack>
  )
}
