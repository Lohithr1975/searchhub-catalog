import { expect, test } from '@playwright/test'

function searchPage(items, page = 0, total = items.length, totalPages = total ? 1 : 0) {
  return { items, page, size: 20, total, totalPages }
}

function product(id, name, category = 'TOOLS', priceCents = 10_000) {
  return { id, name, category, priceCents }
}

test('filters products and pages through server results', async ({ page }) => {
  await page.route('**/api/products/search**', async (route) => {
    const url = new URL(route.request().url())
    const query = url.searchParams.get('q')
    const category = url.searchParams.get('category')
    const pageNumber = Number(url.searchParams.get('page'))
    if (query === 'alpha' && category === 'TOOLS' && pageNumber === 0) {
      await route.fulfill({ json: searchPage([
        product('FIX-001', 'Alpha Drill'), product('FIX-002', 'Alpha Drill', 'TOOLS', 12_000),
      ], 0, 3, 2) })
      return
    }
    if (query === 'alpha' && category === 'TOOLS' && pageNumber === 1) {
      await route.fulfill({ json: searchPage([product('FIX-003', 'Alpha Driver', 'TOOLS', 7_500)], 1, 3, 2) })
      return
    }
    await route.fulfill({ json: searchPage([]) })
  })

  await page.goto('/')
  await page.getByLabel('Product name').fill('alpha')
  await page.getByLabel('Category').selectOption('TOOLS')
  await expect(page.getByText('Alpha Drill').first()).toBeVisible()
  await expect(page.getByText('$100.00')).toBeVisible()
  await expect(page.getByText('3', { exact: true }).first()).toBeVisible()
  await page.getByRole('button', { name: /Next/ }).click()
  await expect(page.getByText('Alpha Driver')).toBeVisible()
  await expect(page.getByText('Page 2 of 2')).toBeVisible()
})

test('shows a visible error when the search API fails', async ({ page }) => {
  await page.route('**/api/products/search**', (route) => route.fulfill({
    status: 503,
    contentType: 'application/json',
    body: JSON.stringify({ error: 'temporarily unavailable' }),
  }))

  await page.goto('/')
  await expect(page.getByRole('alert')).toHaveText('Search is unavailable. Please try again.')
})

test('debounces typing and keeps the newest response', async ({ page }) => {
  const searchRequests = []
  await page.route('**/api/products/search**', async (route) => {
    const url = new URL(route.request().url())
    const query = url.searchParams.get('q')
    searchRequests.push(query)
    if (query === 'alpha') {
      await new Promise((resolve) => setTimeout(resolve, 1200))
      try {
        await route.fulfill({ json: searchPage([product('OLD', 'Stale Alpha')]) })
      } catch {
        return
      }
      return
    }
    if (query === 'alpha drill') {
      await route.fulfill({ json: searchPage([product('NEW', 'Latest Alpha Drill')]) })
      return
    }
    await route.fulfill({ json: searchPage([]) })
  })

  await page.goto('/')
  const search = page.getByLabel('Product name')
  await search.pressSequentially('alpha', { delay: 35 })
  await expect.poll(() => searchRequests).toContain('alpha')
  await search.pressSequentially(' drill', { delay: 35 })
  await expect(page.getByText('Latest Alpha Drill')).toBeVisible()
  await expect(page.getByText('Stale Alpha')).toHaveCount(0)
  const typedSearches = searchRequests.filter(Boolean)
  expect(typedSearches.length).toBeLessThan(6)
  expect(new Set(typedSearches)).toEqual(new Set(['alpha', 'alpha drill']))
})