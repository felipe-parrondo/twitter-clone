# Working on this repository

Chirp is a Twitter clone: a Spring Boot REST API (`backend/`), a React single-page app (`frontend/`) and
Playwright tests (`e2e/`). The design is in [docs/PLAN.md](docs/PLAN.md).

## Commands

| Task | Command |
|---|---|
| API tests with coverage gate | `cd backend && ./mvnw verify` |
| Web checks | `cd frontend && npm run lint && npm run typecheck && npm run format:check && npm test` |
| Browser tests | `cd e2e && npm test` |

API tests start their own PostgreSQL through Testcontainers, so Docker must be running.

## Conventions

**Commits:** small, one purpose each, Conventional Commit subjects, tests in the same commit as the behaviour.
Never squash. The build passes at every commit.

**API**
- Package by feature: `auth`, `user`, `tweet`, `follow`, `like`, `notification`, `live`, `seed`, `common`.
- Controllers translate HTTP and nothing else. Services hold rules and transactions. Entities do not leave services.
- Requests and responses are records. Normalise input in the record's compact constructor, then validate with annotations.
- Errors are `ProblemDetail`. Validation and conflict errors carry an `errors` map of field to message.
- Schema changes are new Flyway migrations. Never edit one that has been committed.
- List queries return everything a row needs in one query. No per-row lookups.
- Lists that grow use `Cursor` and `CursorPage`, never offsets.

**Web**
- Feature folders own their API calls, hooks and components. Shared building blocks live in `components/` and `lib/`.
- Server data lives in TanStack Query, not component state.
- Write base styles for phones, then add `sm:` (640px) and `lg:` (1024px).
- Tests use roles and labels, and mock the network with MSW, not modules.

**Tests** assert behaviour a user or client could observe. No tests that only restate the implementation.
