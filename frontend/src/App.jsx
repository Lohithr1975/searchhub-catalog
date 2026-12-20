import { useEffect, useState } from 'react'

const PAGE_SIZE = 20
const CATEGORIES = ['TOOLS', 'OFFICE', 'ELECTRONICS']

function formatPrice(priceCents) {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
  }).format(priceCents / 100)
}

export default function App() {
  const [query, setQuery] = useState('')
  const [debouncedQuery, setDebouncedQuery] = useState('')
  const [category, setCategory] = useState('')
  const [page, setPage] = useState(0)
  const [results, setResults] = useState({ items: [], total: 0, totalPages: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const timer = window.setTimeout(() => setDebouncedQuery(query.trim()), 300)
    return () => window.clearTimeout(timer)
  }, [query])

  useEffect(() => {
    if (query.trim() !== debouncedQuery) return undefined

    const controller = new AbortController()
    const params = new URLSearchParams({ q: debouncedQuery, page: String(page), size: String(PAGE_SIZE) })
    if (category) params.set('category', category)

    setLoading(true)
    setError('')
    fetch(`/api/products/search?${params}`, { signal: controller.signal })
      .then(async (response) => {
        if (!response.ok) throw new Error('Search is unavailable. Please try again.')
        return response.json()
      })
      .then((data) => {
        if (controller.signal.aborted) return
        setResults(data)
        setLoading(false)
      })
      .catch((requestError) => {
        if (requestError.name === 'AbortError' || controller.signal.aborted) return
        setError(requestError.message || 'Search is unavailable. Please try again.')
        setLoading(false)
      })

    return () => controller.abort()
  }, [category, debouncedQuery, page, query])

  function updateQuery(value) {
    setQuery(value)
    setPage(0)
    setLoading(true)
  }

  function updateCategory(value) {
    setCategory(value)
    setPage(0)
    setLoading(true)
  }

  const waitingForDebounce = query.trim() !== debouncedQuery

  return (
    <main className="catalog-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label="SearchHub Catalog home">
          <span className="brand-mark" aria-hidden="true">S</span>
          <span>SearchHub<span className="brand-light"> / Catalog</span></span>
        </a>
        <span className="catalog-status"><span aria-hidden="true" /> Product index</span>
      </header>

      <section className="search-area" aria-labelledby="page-title">
        <div className="eyebrow">CATALOG SEARCH <span>·</span> 50,007 ITEMS</div>
        <div className="title-row">
          <div>
            <h1 id="page-title">Find your next <em>essential.</em></h1>
            <p className="subtitle">Search the inventory by product name or narrow by category.</p>
          </div>
          <div className="result-total" aria-live="polite">
            <strong>{loading || waitingForDebounce ? '—' : results.total.toLocaleString()}</strong>
            <span>matching items</span>
          </div>
        </div>

        <div className="search-controls">
          <div className="query-control">
            <label htmlFor="product-query">Product name</label>
            <div className="input-wrap">
              <span className="search-glyph" aria-hidden="true" />
              <input
                id="product-query"
                className="form-control"
                value={query}
                onChange={(event) => updateQuery(event.target.value)}
                maxLength={80}
                placeholder="Try “alpha drill”"
                autoComplete="off"
              />
              {query && <button className="clear-button" type="button" onClick={() => updateQuery('')} aria-label="Clear search">×</button>}
            </div>
          </div>
          <div className="category-control">
            <label htmlFor="category-select">Category</label>
            <select
              id="category-select"
              className="form-select"
              value={category}
              onChange={(event) => updateCategory(event.target.value)}
            >
              <option value="">All categories</option>
              {CATEGORIES.map((item) => <option key={item} value={item}>{item[0] + item.slice(1).toLowerCase()}</option>)}
            </select>
          </div>
        </div>
      </section>

      <section className="results-section" aria-labelledby="results-title">
        <div className="results-heading">
          <h2 id="results-title">Products <span>{loading || waitingForDebounce ? '…' : results.total.toLocaleString()}</span></h2>
          <span className="sort-note">Sorted by name <span aria-hidden="true">↑</span></span>
        </div>

        <div className="table-frame">
          <table className="table catalog-table mb-0">
            <thead>
              <tr><th scope="col">Product</th><th scope="col">Category</th><th scope="col" className="price-cell">Price</th></tr>
            </thead>
            <tbody aria-live="polite" aria-busy={loading || waitingForDebounce}>
              {loading || waitingForDebounce ? (
                <tr><td className="state-cell" colSpan="3"><span className="spinner-border spinner-border-sm" aria-hidden="true" /> Loading products</td></tr>
              ) : error ? (
                <tr><td className="state-cell error-cell" colSpan="3" role="alert">{error}</td></tr>
              ) : results.items.length === 0 ? (
                <tr><td className="state-cell empty-cell" colSpan="3"><strong>No matching products</strong><span>Try a shorter name or another category.</span></td></tr>
              ) : results.items.map((item) => (
                <tr key={item.id}>
                  <td><span className="product-name">{item.name}</span><span className="product-id">{item.id}</span></td>
                  <td><span className={`category-tag category-${item.category.toLowerCase()}`}>{item.category}</span></td>
                  <td className="price-cell">{formatPrice(item.priceCents)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <footer className="pagination-row">
          <span>{loading || waitingForDebounce ? ' ' : results.total === 0 ? 'No results to display' : `Page ${page + 1} of ${results.totalPages}`}</span>
          <div className="pagination-actions">
            <button type="button" className="btn btn-outline-secondary" onClick={() => setPage((value) => Math.max(0, value - 1))} disabled={page === 0 || loading || waitingForDebounce}>Previous</button>
            <button type="button" className="btn btn-dark" onClick={() => setPage((value) => value + 1)} disabled={page + 1 >= results.totalPages || loading || waitingForDebounce}>Next <span aria-hidden="true">→</span></button>
          </div>
        </footer>
      </section>
      <div className="page-foot"><span>SEARCHHUB INVENTORY</span><span>Live catalog · USD</span></div>
    </main>
  )
}
