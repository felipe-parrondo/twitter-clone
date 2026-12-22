import { QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import { userEvent } from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { MemoryRouter } from 'react-router'
import { App } from '@/App'
import type { Account } from '@/features/auth/session'
import { createQueryClient } from '@/lib/queryClient'
import { server } from '@/test/server'

/** Renders the whole app at a path, optionally with someone logged in. */
export function renderApp(path: string, { as }: { as?: Account } = {}) {
  if (as) server.use(http.get('/api/auth/me', () => HttpResponse.json(as)))

  render(
    <QueryClientProvider client={createQueryClient()}>
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </QueryClientProvider>,
  )
  return userEvent.setup()
}
