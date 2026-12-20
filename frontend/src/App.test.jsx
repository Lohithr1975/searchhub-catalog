import { afterEach, expect, it, vi } from 'vitest'
import { cleanup, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import App from './App.jsx'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

it('debounces name search and renders public product results', async () => {
  const fetchMock = vi.fn().mockResolvedValue({
    ok: true,
    json: async () => ({
      items: [{ id: 'FIX-001', name: 'Alpha Drill', category: 'TOOLS', priceCents: 10_000 }],
      page: 0,
      size: 20,
      total: 1,
      totalPages: 1,
    }),
  })
  vi.stubGlobal('fetch', fetchMock)
  const user = userEvent.setup()

  render(<App />)
  const search = screen.getByLabelText('Product name')
  await user.type(search, 'alpha')

  await waitFor(() => expect(screen.getByText('Alpha Drill')).toBeInTheDocument())
  expect(fetchMock).toHaveBeenLastCalledWith(
    '/api/products/search?q=alpha&page=0&size=20',
    expect.objectContaining({ signal: expect.any(AbortSignal) }),
  )
  expect(screen.getByText('$100.00')).toBeInTheDocument()
})

it('shows a useful empty state for unmatched products', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
    ok: true,
    json: async () => ({ items: [], page: 0, size: 20, total: 0, totalPages: 0 }),
  }))

  render(<App />)
  await waitFor(() => expect(screen.getByText('No matching products')).toBeInTheDocument())
})
