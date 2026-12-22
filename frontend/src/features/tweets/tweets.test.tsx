import { screen, waitFor, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { beforeEach, expect, it } from 'vitest'
import { ada, grace, pageOf, profileOf, tweetBy } from '@/test/data'
import { renderApp } from '@/test/renderApp'
import { problem, server } from '@/test/server'

beforeEach(() => {
  server.use(
    http.get('/api/users/ada', () => HttpResponse.json(profileOf(ada))),
    http.get('/api/users/grace', () => HttpResponse.json(profileOf(grace))),
  )
})

it('posts a tweet, clears the composer and shows it on the timeline', async () => {
  let body: unknown
  server.use(
    http.get('/api/timeline', () => HttpResponse.json(pageOf([tweetBy(grace, 'Earlier')]))),
    http.post('/api/tweets', async ({ request }) => {
      body = await request.json()
      return HttpResponse.json(tweetBy(ada, 'Hello, world'), { status: 201 })
    }),
  )
  const user = renderApp('/', { as: ada })
  const composer = await screen.findByLabelText('What’s happening?')
  const button = screen.getByRole('button', { name: 'Tweet' })
  expect(button).toBeDisabled()
  await screen.findByText('Earlier')

  await user.type(composer, 'Hello, world')
  await user.click(button)

  await waitFor(() => expect(composer).toHaveValue(''))
  expect(body).toEqual({ content: 'Hello, world' })
  const tweets = screen.getAllByRole('article')
  expect(tweets[0]).toHaveTextContent('Hello, world')
  expect(tweets[1]).toHaveTextContent('Earlier')
})

it('counts emoji once and blocks tweets over 280 characters', async () => {
  const user = renderApp('/', { as: ada })
  const composer = await screen.findByLabelText('What’s happening?')

  await user.click(composer)
  await user.paste('🐦'.repeat(280))
  expect(screen.getByText('0')).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Tweet' })).toBeEnabled()

  await user.paste('!')
  expect(screen.getByText('-1')).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Tweet' })).toBeDisabled()
})

it('keeps the text when a tweet fails to post', async () => {
  server.use(http.post('/api/tweets', () => problem(500, 'Try again.')))
  const user = renderApp('/', { as: ada })

  await user.type(await screen.findByLabelText('What’s happening?'), 'Precious words')
  await user.click(screen.getByRole('button', { name: 'Tweet' }))

  expect(await screen.findByRole('alert')).toHaveTextContent('Try again.')
  expect(screen.getByLabelText('What’s happening?')).toHaveValue('Precious words')
})

it('deletes your own tweet after confirmation', async () => {
  const deleted: string[] = []
  server.use(
    http.get('/api/users/ada/tweets', () =>
      HttpResponse.json(pageOf([tweetBy(ada, 'Keep me'), tweetBy(ada, 'Oops')])),
    ),
    http.delete('/api/tweets/:id', ({ params }) => {
      deleted.push(params.id as string)
      return new HttpResponse(null, { status: 204 })
    }),
  )
  const user = renderApp('/u/ada', { as: ada })
  const tweet = (await screen.findByText('Oops')).closest('article')!

  await user.click(within(tweet).getByRole('button', { name: 'Delete tweet' }))
  await user.click(screen.getByRole('button', { name: 'Cancel' }))
  expect(deleted).toHaveLength(0)

  await user.click(within(tweet).getByRole('button', { name: 'Delete tweet' }))
  await user.click(screen.getByRole('button', { name: 'Delete' }))

  await waitFor(() => expect(screen.queryByText('Oops')).not.toBeInTheDocument())
  expect(screen.getByText('Keep me')).toBeInTheDocument()
  expect(deleted).toHaveLength(1)
})

it('offers no delete button on other people’s tweets', async () => {
  server.use(
    http.get('/api/users/grace/tweets', () => HttpResponse.json(pageOf([tweetBy(grace, 'Mine')]))),
  )
  renderApp('/u/grace', { as: ada })

  expect(await screen.findByText('Mine')).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: 'Delete tweet' })).not.toBeInTheDocument()
})

it('points someone with an empty timeline to people they can follow', async () => {
  const user = renderApp('/', { as: ada })

  await user.click(await screen.findByRole('link', { name: 'Find people' }))

  expect(await screen.findByRole('heading', { name: 'Search' })).toBeInTheDocument()
})

it('returns to the timeline after writing on the compose page', async () => {
  server.use(
    http.post('/api/tweets', () =>
      HttpResponse.json(tweetBy(ada, 'From my phone'), { status: 201 }),
    ),
  )
  const user = renderApp('/', { as: ada })

  await user.click(await screen.findByRole('link', { name: 'Write a tweet' }))
  await user.type(screen.getByLabelText('What’s happening?'), 'From my phone')
  await user.click(screen.getByRole('button', { name: 'Tweet' }))

  expect(await screen.findByRole('heading', { name: 'Home' })).toBeInTheDocument()
  expect(await screen.findByText('From my phone')).toBeInTheDocument()
})

it('likes and unlikes a tweet', async () => {
  const requests: string[] = []
  server.use(
    http.get('/api/timeline', () =>
      HttpResponse.json(pageOf([{ ...tweetBy(grace, 'Like me'), likeCount: 4 }])),
    ),
    http.all('/api/tweets/:id/like', ({ request }) => {
      requests.push(request.method)
      return new HttpResponse(null, { status: 204 })
    }),
  )
  const user = renderApp('/', { as: ada })

  await user.click(await screen.findByRole('button', { name: 'Like, 4 likes', pressed: false }))
  await user.click(await screen.findByRole('button', { name: 'Like, 5 likes', pressed: true }))

  expect(await screen.findByRole('button', { name: 'Like, 4 likes', pressed: false })).toBeVisible()
  await waitFor(() => expect(requests).toEqual(['PUT', 'DELETE']))
})

it('shows a like at once, and takes it back if it fails', async () => {
  let refuse = () => {}
  const refused = new Promise<void>((resolve) => (refuse = resolve))
  server.use(
    http.get('/api/timeline', () => HttpResponse.json(pageOf([tweetBy(grace, 'Going, going')]))),
    http.put('/api/tweets/:id/like', async () => {
      await refused
      return problem(404, 'That tweet no longer exists.')
    }),
  )
  const user = renderApp('/', { as: ada })

  await user.click(await screen.findByRole('button', { name: 'Like, 0 likes' }))
  expect(screen.getByRole('button', { name: 'Like, 1 like', pressed: true })).toBeInTheDocument()

  refuse()
  expect(await screen.findByRole('alert')).toHaveTextContent('That tweet no longer exists.')
  expect(screen.getByRole('button', { name: 'Like, 0 likes', pressed: false })).toBeInTheDocument()
})
