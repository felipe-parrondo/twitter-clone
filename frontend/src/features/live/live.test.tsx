import { screen, waitFor } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { afterEach, expect, it } from 'vitest'
import type { Tweet } from '@/features/tweets/tweets'
import { ada, grace, pageOf, tweetBy } from '@/test/data'
import {
  connectionCount,
  interruptConnection,
  refuseConnection,
  sendEvent,
  setHidden,
} from '@/test/live'
import { renderApp } from '@/test/renderApp'
import { problem, server } from '@/test/server'

afterEach(() => setHidden(false))

/** Serves a timeline that a test can add to. */
function serveTimeline(...tweets: Tweet[]) {
  server.use(http.get('/api/timeline', () => HttpResponse.json(pageOf(tweets))))
  return tweets
}

const showButton = { name: 'Show new tweets' }

it('offers new tweets without moving the ones being read', async () => {
  const timeline = serveTimeline(tweetBy(grace, 'Earlier'))
  const user = renderApp('/', { as: ada })
  await screen.findByText('Earlier')

  timeline.unshift(tweetBy(grace, 'Just now'))
  sendEvent('tweet', timeline[0].id)

  const button = await screen.findByRole('button', showButton)
  expect(screen.queryByText('Just now')).not.toBeInTheDocument()

  await user.click(button)
  expect(await screen.findByText('Just now')).toBeInTheDocument()
  await waitFor(() => expect(screen.queryByRole('button', showButton)).not.toBeInTheDocument())
})

it('stops offering a tweet that was deleted in the meantime', async () => {
  const [earlier] = serveTimeline(tweetBy(grace, 'Earlier'))
  const user = renderApp('/', { as: ada })
  await screen.findByText('Earlier')

  sendEvent('tweet', earlier.id + 1)
  await user.click(await screen.findByRole('button', showButton))

  await waitFor(() => expect(screen.queryByRole('button', showButton)).not.toBeInTheDocument())
})

it('counts new notifications as they arrive', async () => {
  let count = 0
  server.use(http.get('/api/notifications/unread-count', () => HttpResponse.json({ count })))
  renderApp('/', { as: ada })
  await screen.findByRole('link', { name: 'Notifications' })

  count = 3
  sendEvent('notifications', 'changed')

  expect(await screen.findByRole('link', { name: 'Notifications, 3 new' })).toBeInTheDocument()
})

it('catches up after losing the connection', async () => {
  const timeline = serveTimeline(tweetBy(grace, 'Earlier'))
  renderApp('/', { as: ada })
  await screen.findByText('Earlier')

  timeline.unshift(tweetBy(grace, 'Missed'))
  interruptConnection()

  expect(await screen.findByRole('button', showButton)).toBeInTheDocument()
})

it('hangs up while the app is not on screen', async () => {
  renderApp('/', { as: ada })
  await screen.findByRole('link', { name: 'Notifications' })
  expect(connectionCount()).toBe(1)

  setHidden(true)
  expect(connectionCount()).toBe(0)

  setHidden(false)
  expect(connectionCount()).toBe(1)
})

it('goes to the login page if the session has ended', async () => {
  renderApp('/', { as: ada })
  await screen.findByRole('link', { name: 'Notifications' })

  server.use(http.get('/api/notifications/unread-count', () => problem(401, 'Log in to continue.')))
  refuseConnection()

  expect(await screen.findByRole('button', { name: 'Log in' })).toBeInTheDocument()
  expect(connectionCount()).toBe(0)
})
