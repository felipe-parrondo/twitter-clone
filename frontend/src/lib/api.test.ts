import { http, HttpResponse } from 'msw'
import { expect, it } from 'vitest'
import { api } from '@/lib/api'
import { problem, server } from '@/test/server'

it('returns the parsed body, or nothing for an empty response', async () => {
  server.use(
    http.get('/api/full', () => HttpResponse.json({ ok: true })),
    http.get('/api/empty', () => new HttpResponse(null, { status: 204 })),
  )

  await expect(api('/api/full')).resolves.toEqual({ ok: true })
  await expect(api('/api/empty')).resolves.toBeUndefined()
})

it('carries the API’s message and field errors', async () => {
  server.use(http.get('/api/bad', () => problem(400, 'Fix this.', { bio: 'Too long' })))

  await expect(api('/api/bad')).rejects.toMatchObject({
    status: 400,
    message: 'Fix this.',
    fieldErrors: { bio: 'Too long' },
  })
})

it('hides error pages that did not come from the API', async () => {
  server.use(
    http.get('/api/down', () => HttpResponse.html('<h1>Bad gateway</h1>', { status: 502 })),
  )

  await expect(api('/api/down')).rejects.toMatchObject({
    status: 502,
    message: 'Something went wrong on our side. Try again in a moment.',
  })
})

it('explains a network failure', async () => {
  server.use(http.get('/api/offline', () => HttpResponse.error()))

  await expect(api('/api/offline')).rejects.toMatchObject({ status: 0 })
})
