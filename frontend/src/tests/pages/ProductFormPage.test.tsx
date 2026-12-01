import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { ProductFormPage } from '../../pages/ProductFormPage'

const categoryId = 'cat-1'
const textId = 'attr-text'
const numberId = 'attr-number'
const boolId = 'attr-bool'
const dictId = 'attr-dict'
const dictionaryId = 'dict-1'

async function selectMuiOption(label: string, optionName: string) {
  const field = await screen.findByLabelText(label)
  fireEvent.mouseDown(field)
  const option = await screen.findByRole('option', { name: optionName })
  fireEvent.click(option)
}

function mockFetch() {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const href = String(input)
    const method = init?.method ?? 'GET'

    if (href.startsWith('/api/categories/tree')) {
      return {
        ok: true,
        json: async () => [
          {
            id: categoryId,
            parentId: null,
            name: 'Books',
            path: '/books',
            pathLabel: 'Books',
            children: [],
          },
        ],
      }
    }

    if (href.includes('/effective-attributes')) {
      return {
        ok: true,
        json: async () => [
          {
            id: textId,
            code: 'title',
            name: 'Title',
            type: 'TEXT',
            required: true,
            multiValue: false,
            dictionaryId: null,
            ownerCategoryId: categoryId,
          },
          {
            id: numberId,
            code: 'pages',
            name: 'Pages',
            type: 'NUMBER',
            required: false,
            multiValue: false,
            dictionaryId: null,
            ownerCategoryId: categoryId,
          },
          {
            id: boolId,
            code: 'featured',
            name: 'Featured',
            type: 'BOOLEAN',
            required: false,
            multiValue: false,
            dictionaryId: null,
            ownerCategoryId: categoryId,
          },
          {
            id: dictId,
            code: 'publisher',
            name: 'Publisher',
            type: 'DICTIONARY',
            required: false,
            multiValue: true,
            dictionaryId,
            ownerCategoryId: categoryId,
          },
        ],
      }
    }

    if (href.startsWith(`/api/dictionaries/${dictionaryId}/values`) && method === 'GET') {
      return {
        ok: true,
        json: async () => ({ content: [], page: 0, size: 20, totalElements: 0 }),
      }
    }

    if (href === '/api/products' && method === 'POST') {
      return {
        ok: true,
        status: 201,
        json: async () => ({
          id: 'prod-1',
          ean: '123',
          name: 'Widget',
          categoryId,
          categoryPathLabel: 'Books',
          status: 'DRAFT',
          completenessFilled: 1,
          completenessTotal: 1,
          updatedAt: '2026-01-01T00:00:00Z',
          version: 0,
          attributes: [],
        }),
      }
    }

    return { ok: true, json: async () => ({}) }
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

function renderCreate() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={['/products/new']}>
        <Routes>
          <Route path="/products/new" element={<ProductFormPage mode="create" />} />
          <Route path="/products/:id" element={<div>Saved</div>} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('ProductFormPage', () => {
  afterEach(() => {
    cleanup()
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('renders controls for each attribute type after category select', async () => {
    mockFetch()
    renderCreate()

    await selectMuiOption('Category', 'Books')

    expect(await screen.findByLabelText('Title value 1')).toBeTruthy()
    expect(screen.getByLabelText('Pages value 1')).toBeTruthy()
    expect(screen.getByLabelText('Featured value 1')).toBeTruthy()
    expect(document.querySelector('[data-attr-type="DICTIONARY"]')).toBeTruthy()
    expect(screen.getByText('Add value')).toBeTruthy()
  })

  it('Reload on OPTIMISTIC_LOCK applies current version into the form', async () => {
    const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
      const href = String(input)
      const method = init?.method ?? 'GET'

      if (href.startsWith('/api/categories/tree')) {
        return {
          ok: true,
          json: async () => [
            {
              id: categoryId,
              parentId: null,
              name: 'Books',
              path: '/books',
              pathLabel: 'Books',
              children: [],
            },
          ],
        }
      }
      if (href.includes('/effective-attributes')) {
        return {
          ok: true,
          json: async () => [
            {
              id: textId,
              code: 'title',
              name: 'Title',
              type: 'TEXT',
              required: true,
              multiValue: false,
              dictionaryId: null,
              ownerCategoryId: categoryId,
            },
          ],
        }
      }
      if (href === '/api/products/prod-1' && method === 'GET') {
        return {
          ok: true,
          json: async () => ({
            id: 'prod-1',
            ean: '111',
            name: 'Local',
            categoryId,
            categoryPathLabel: 'Books',
            status: 'DRAFT',
            completenessFilled: 1,
            completenessTotal: 1,
            updatedAt: '2026-01-01T00:00:00Z',
            version: 1,
            attributes: [
              { attributeDefinitionId: textId, code: 'title', values: [{ text: 'Local title' }] },
            ],
          }),
        }
      }
      if (href === '/api/products/prod-1' && method === 'PUT') {
        return {
          ok: false,
          status: 409,
          json: async () => ({
            type: 'https://catalog.local/problems/optimistic_lock',
            code: 'OPTIMISTIC_LOCK',
            message: 'Product was modified by another request',
            fields: [],
            current: {
              id: 'prod-1',
              ean: '999',
              name: 'Server wins',
              categoryId,
              categoryPathLabel: 'Books',
              status: 'DRAFT',
              completenessFilled: 1,
              completenessTotal: 1,
              updatedAt: '2026-01-02T00:00:00Z',
              version: 2,
              attributes: [
                {
                  attributeDefinitionId: textId,
                  code: 'title',
                  values: [{ text: 'Server title' }],
                },
              ],
            },
          }),
        }
      }
      return { ok: true, json: async () => ({}) }
    })
    vi.stubGlobal('fetch', fetchMock)

    const client = new QueryClient({
      defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
    })
    render(
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={['/products/prod-1']}>
          <Routes>
            <Route
              path="/products/:id"
              element={<ProductFormPage mode="edit" productId="prod-1" />}
            />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>,
    )

    expect(await screen.findByDisplayValue('Local title')).toBeTruthy()
    fireEvent.change(screen.getByLabelText('Title value 1'), {
      target: { value: 'Draft conflict' },
    })
    fireEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(await screen.findByRole('dialog', { name: /Product was modified/i })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Reload' }))

    expect(await screen.findByDisplayValue('Server title')).toBeTruthy()
    expect(screen.getByDisplayValue('Server wins')).toBeTruthy()
    expect(screen.getByDisplayValue('999')).toBeTruthy()
  })

  it('submits a body that always includes attributes array', async () => {
    const fetchMock = mockFetch()
    renderCreate()

    fireEvent.change(await screen.findByLabelText('EAN'), { target: { value: '590123' } })
    fireEvent.change(screen.getByLabelText('Name'), { target: { value: 'Widget' } })

    await selectMuiOption('Category', 'Books')

    const title = await screen.findByLabelText('Title value 1')
    fireEvent.change(title, { target: { value: 'Hello' } })

    const form = title.closest('form')
    expect(form).toBeTruthy()
    fireEvent.submit(form!)

    await waitFor(() => {
      const postCall = fetchMock.mock.calls.find(
        (call) => String(call[0]) === '/api/products' && call[1]?.method === 'POST',
      )
      expect(postCall).toBeDefined()
      const body = JSON.parse(String(postCall![1]?.body))
      expect(Array.isArray(body.attributes)).toBe(true)
      expect(body.attributes).toEqual(
        expect.arrayContaining([
          expect.objectContaining({
            attributeDefinitionId: textId,
            values: [{ text: 'Hello' }],
          }),
        ]),
      )
    })
  })
})
