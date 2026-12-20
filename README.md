# SearchHub Catalog

A small product-prefix search app: Spring Boot + MongoDB API and a React/Bootstrap page. It implements the search contract from the Greenfield spec only; authentication, admin actions, and deployment are intentionally out of scope.

## Run locally

Prerequisites: Java 17+, Maven 3.9+, Node.js 20+, and Docker Desktop.

1. Start MongoDB from the project root: `docker compose up -d`.
2. Start the API: `cd backend` then `mvn spring-boot:run`.
3. In another terminal, start the UI: `cd frontend`, `npm install`, then `npm run dev`.
4. Open `http://localhost:5173`.

The API listens on port 8080. It seeds 50,000 generated products and seven deterministic search fixtures when the products collection is empty.

## Search API

`GET /api/products/search?q=alpha&category=TOOLS&page=0&size=20`

Search is a literal, case-insensitive name prefix; blank `q` matches every active product. Category is optional and must be exactly `TOOLS`, `OFFICE`, or `ELECTRONICS`. Pages are zero-based (0-1000), sizes are 1-100, and responses contain public product fields plus exact totals. Results are ordered by normalized name and ID.

## Tests

- Backend: `cd backend && mvn test`. Unit and embedded-Mongo integration tests verify validation, fixture search, literal metacharacters, pagination, indexes, and query plan. The first run downloads the embedded MongoDB binary; Docker is not needed for tests.
- Frontend unit tests: `cd frontend && npm test`.
- Browser journeys: `cd frontend && npx playwright install chromium` (first run), then `npm run test:e2e`.

## Search benchmark

Local diagnostic run on Windows 11, 12 processors, Java 22, and a 3,924 MiB maximum JVM heap: 50,007 seeded products, 10 warmups followed by 60 sequential broad searches. Observed p50 was 52.081 ms, p95 55.110 ms, and max 61.166 ms. The integration test checks the sorted active-product query plan contains an index scan (`IXSCAN`). These timings are machine-specific; reproduce with `mvn -Dtest=ProductSearchIntegrationTest test` from `backend`.
