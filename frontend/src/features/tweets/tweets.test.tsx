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

it('posts a tweet and clears the composer', async () => {
  let body: unknown
  server.use(
    http.post('/api/tweets', async ({ request }) => {
      body = await request.json()
      return HttpResponse.json(tweetBy(ada, 'Hello, world'), { status: 201 })
    }),
  )
  const user = renderApp('/', { as: ada })
  const composer = await screen.findByLabelText('What’s happening?')
  const button = screen.getByRole('button', { name: 'Tweet' })
  expect(button).toBeDisabled()

  await user.type(composer, 'Hello, world')
  await user.click(button)

  await waitFor(() => expect(composer).toHaveValue(''))
  expect(body).toEqual({ content: 'Hello, world' })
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
