import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'

/** An API with nobody logged in and no content. Tests add handlers for what they exercise. */
export const server = setupServer(
  http.get('/api/auth/me', () => problem(401, 'Log in to continue.')),
  http.get('/api/auth/csrf', () => {
    document.cookie = 'XSRF-TOKEN=test-token'
    return new HttpResponse(null, { status: 204 })
  }),
  http.get('/api/timeline', () => HttpResponse.json({ items: [], nextCursor: null })),
  http.get('/api/notifications/unread-count', () => HttpResponse.json({ count: 0 })),
  http.get('/api/users', () => HttpResponse.json([])),
)

/** An error in the format the API uses for all of them. */
export function problem(status: number, detail: string, errors?: Record<string, string>) {
  return HttpResponse.json({ status, detail, errors }, { status })
}
