/** An error the API described, or a failure to reach it at all (status 0). */
export class ApiError extends Error {
  readonly status: number
  readonly fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

type RequestOptions = {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  /** A form is sent as it is, and anything else as JSON. */
  body?: unknown
}

/** Calls the API on this origin. The browser attaches the session cookie by itself. */
export async function api<T = void>(
  path: string,
  { method = 'GET', body }: RequestOptions = {},
): Promise<T> {
  const headers: Record<string, string> = {}
  const isForm = body instanceof FormData
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json'
  if (method !== 'GET') headers['X-XSRF-TOKEN'] = await csrfToken()

  const response = await send(path, {
    method,
    headers,
    body: isForm ? body : JSON.stringify(body),
  })
  const text = await response.text()
  if (!response.ok) throw toApiError(response.status, text)
  return (text ? JSON.parse(text) : undefined) as T
}

async function send(path: string, init?: RequestInit) {
  try {
    return await fetch(path, init)
  } catch {
    throw new ApiError(0, 'Chirp can’t be reached. Check your connection and try again.')
  }
}

/** The API accepts a write only if it echoes the CSRF cookie. Logging out clears that cookie. */
async function csrfToken() {
  if (!readCookie('XSRF-TOKEN')) await send('/api/auth/csrf')
  return readCookie('XSRF-TOKEN') ?? ''
}

function readCookie(name: string) {
  return document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(`${name}=`))
    ?.slice(name.length + 1)
}

function toApiError(status: number, text: string) {
  try {
    const problem = JSON.parse(text) as { detail?: string; errors?: Record<string, string> }
    if (problem.detail) return new ApiError(status, problem.detail, problem.errors)
  } catch {
    // Not one of the API's own errors, such as a proxy's HTML page.
  }
  return new ApiError(status, 'Something went wrong on our side. Try again in a moment.')
}

/** The messages to show next to form fields, if the error has any. */
export function fieldErrors(error: Error | null): Record<string, string> {
  return error instanceof ApiError ? error.fieldErrors : {}
}
