import { Autocomplete, CircularProgress, Stack, TextField, Typography } from '@mui/material'
import { useEffect, useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ApiError } from '../../api/http'
import { createDictionaryValue, searchDictionaryValues } from '../../api/dictionaries'

type Selected = { id: string; label: string } | null

type Option =
  | { kind: 'value'; id: string; label: string }
  | { kind: 'create'; label: string }

type Props = {
  dictionaryId: string
  value: Selected
  onChange: (next: Selected) => void
  id?: string
  label?: string
}

export function DictCombobox({ dictionaryId, value, onChange, id, label }: Props) {
  const [inputValue, setInputValue] = useState('')
  const [debouncedQ, setDebouncedQ] = useState('')
  const [open, setOpen] = useState(false)
  const [creating, setCreating] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const handle = window.setTimeout(() => setDebouncedQ(inputValue), 300)
    return () => window.clearTimeout(handle)
  }, [inputValue])

  const searchQuery = useQuery({
    queryKey: ['dictionaries', dictionaryId, 'values', debouncedQ],
    queryFn: () => searchDictionaryValues(dictionaryId, debouncedQ),
    enabled: Boolean(dictionaryId) && open,
  })

  const options = useMemo<Option[]>(() => {
    const values: Option[] = (searchQuery.data?.content ?? []).map((item) => ({
      kind: 'value',
      id: item.id,
      label: item.value,
    }))
    const trimmed = inputValue.trim()
    const exact = values.some((o) => o.kind === 'value' && o.label.toLowerCase() === trimmed.toLowerCase())
    if (trimmed && !exact) {
      values.push({ kind: 'create', label: trimmed })
    }
    return values
  }, [searchQuery.data, inputValue])

  async function handleCreate(label: string) {
    setCreating(true)
    setError(null)
    try {
      const created = await createDictionaryValue(dictionaryId, label)
      onChange({ id: created.id, label: created.value })
      setInputValue('')
      setOpen(false)
    } catch (err) {
      if (err instanceof ApiError && err.status === 409) {
        const page = await searchDictionaryValues(dictionaryId, label)
        const match =
          page.content.find((v) => v.value.toLowerCase() === label.toLowerCase()) ??
          page.content[0]
        if (match) {
          onChange({ id: match.id, label: match.value })
          setInputValue('')
          setOpen(false)
        } else {
          setError('Value already exists; search and select it')
        }
      } else {
        setError(err instanceof Error ? err.message : 'Create failed')
      }
    } finally {
      setCreating(false)
    }
  }

  return (
    <Stack spacing={0.5} sx={{ width: '100%', minWidth: 0 }}>
      <Autocomplete<Option, false, false, false>
        id={id}
        open={open}
        onOpen={() => setOpen(true)}
        onClose={() => setOpen(false)}
        options={options}
        loading={searchQuery.isFetching || creating}
        filterOptions={(x) => x}
        value={
          value
            ? { kind: 'value', id: value.id, label: value.label }
            : null
        }
        inputValue={value ? value.label : inputValue}
        onInputChange={(_, next, reason) => {
          if (reason === 'reset') return
          if (value) {
            onChange(null)
          }
          setInputValue(next)
          setOpen(true)
        }}
        onChange={(_, next) => {
          if (!next) {
            onChange(null)
            setInputValue('')
            return
          }
          if (next.kind === 'create') {
            void handleCreate(next.label)
            return
          }
          onChange({ id: next.id, label: next.label })
          setInputValue('')
        }}
        getOptionLabel={(opt) =>
          opt.kind === 'create' ? `Create «${opt.label}»` : opt.label
        }
        isOptionEqualToValue={(a, b) =>
          a.kind === 'value' && b.kind === 'value' && a.id === b.id
        }
        renderInput={(params) => (
          <TextField
            {...params}
            size="small"
            label={label}
            placeholder="Search or create…"
            slotProps={{
              ...params.slotProps,
              ...(label ? { inputLabel: { shrink: true } } : {}),
              input: {
                ...params.slotProps.input,
                endAdornment: (
                  <>
                    {(searchQuery.isFetching || creating) && (
                      <CircularProgress color="inherit" size={16} />
                    )}
                    {params.slotProps.input.endAdornment}
                  </>
                ),
              },
            }}
          />
        )}
      />
      {error && (
        <Typography color="error" role="alert" variant="body2">
          {error}
        </Typography>
      )}
    </Stack>
  )
}
