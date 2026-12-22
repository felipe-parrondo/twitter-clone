import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import type { Account } from '@/features/auth/session'

export const ada: Account = {
  email: 'ada@example.com',
  username: 'ada',
  displayName: 'Ada Lovelace',
  bio: '',
}

/** An API with nobody logged in. Tests add handlers for what they exercise. */
export const server = setupServer(
  http.get('/api/auth/me', () => problem(401, 'Log in to continue.')),
  http.get('/api/auth/csrf', () => {
    document.cookie = 'XSRF-TOKEN=test-token'
    return new HttpResponse(null, { status: 204 })
  }),
)

/** An error in the format the API uses for all of them. */
export function problem(status: number, detail: string, errors?: Record<string, string>) {
  return HttpResponse.json({ status, detail, errors }, { status })
}
