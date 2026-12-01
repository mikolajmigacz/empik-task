import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { ProductListPage } from '../../pages/ProductListPage'

function renderList(initialEntry: string) {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  })
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[initialEntry]}>
        <Routes>
          <Route path="/products" element={<ProductListPage />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

describe('ProductListPage URL → API', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('fetches products with query params from the URL', async () => {
    const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
      const href = String(input)
      if (href.startsWith('/api/products')) {
        return {
          ok: true,
          json: async () => ({
            content: [],
            page: 1,
            size: 20,
            totalElements: 0,
          }),
        }
      }
      if (href.startsWith('/api/categories/tree')) {
        return { ok: true, json: async () => [] }
      }
      return { ok: true, json: async () => [] }
    })
    vi.stubGlobal('fetch', fetchMock)

    renderList('/products?q=widget&status=DRAFT&page=1&sort=name&order=asc')

    await waitFor(() => {
      expect(
        fetchMock.mock.calls.some((call) => String(call[0]).startsWith('/api/products')),
      ).toBe(true)
    })

    const productsCall = fetchMock.mock.calls
      .map((call) => String(call[0]))
      .find((url) => url.startsWith('/api/products'))

    expect(productsCall).toBeDefined()
    const url = new URL(productsCall!, 'http://localhost')
    expect(url.searchParams.get('q')).toBe('widget')
    expect(url.searchParams.get('status')).toBe('DRAFT')
    expect(url.searchParams.get('page')).toBe('1')
    expect(url.searchParams.get('sort')).toBe('name')
    expect(url.searchParams.get('order')).toBe('asc')
  })
})
