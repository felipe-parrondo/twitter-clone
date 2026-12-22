import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { expect, it } from 'vitest'
import type { Notification } from '@/features/notifications/notifications'
import { ada, grace, pageOf } from '@/test/data'
import { renderApp } from '@/test/renderApp'
import { server } from '@/test/server'

const like: Notification = {
  id: 7,
  type: 'LIKE',
  createdAt: '2026-01-15T12:00:00Z',
  read: false,
  actor: grace,
  tweetId: 3,
  tweetContent: 'Hello, world',
}
const reply: Notification = { ...like, id: 6, type: 'REPLY', tweetId: 4, tweetContent: 'Hi, Ada' }
const follow: Notification = {
  ...like,
  id: 5,
  type: 'FOLLOW',
  read: true,
  tweetId: null,
  tweetContent: null,
}

it('shows what happened and marks it as read', async () => {
  let newestSeenId: number | undefined
  server.use(
    http.get('/api/notifications/unread-count', () =>
      HttpResponse.json({ count: newestSeenId ? 0 : 2 }),
    ),
    http.get('/api/notifications', () => HttpResponse.json(pageOf([like, reply, follow]))),
    http.post('/api/notifications/read', async ({ request }) => {
      newestSeenId = ((await request.json()) as { newestSeenId: number }).newestSeenId
      return new HttpResponse(null, { status: 204 })
    }),
  )
  const user = renderApp('/', { as: ada })

  await user.click(await screen.findByRole('link', { name: 'Notifications, 2 new' }))

  const [first, second, third] = await screen.findAllByRole('article')
  expect(first).toHaveTextContent('New: Grace Hopper liked your tweetHello, world')
  expect(second).toHaveTextContent('New: Grace Hopper replied to your tweetHi, Ada')
  expect(within(second).getByRole('link', { name: /replied/ })).toHaveAttribute('href', '/t/4')
  expect(third).toHaveTextContent(/^Grace Hopper followed you/)

  expect(await screen.findByRole('link', { name: 'Notifications' })).toBeInTheDocument()
  expect(newestSeenId).toBe(7)
  expect(first).toHaveTextContent('New:') // still highlighted while you are reading it
})

it('explains the page before anything has happened', async () => {
  server.use(http.get('/api/notifications', () => HttpResponse.json(pageOf([]))))
  renderApp('/notifications', { as: ada })

  expect(await screen.findByText('Nothing yet')).toBeInTheDocument()
})
