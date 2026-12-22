import { screen, waitFor } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { expect, it } from 'vitest'
import { ada, grace, pageOf, profileOf, summaryOf } from '@/test/data'
import { renderApp } from '@/test/renderApp'
import { problem, server } from '@/test/server'

const noContent = () => new HttpResponse(null, { status: 204 })

it('follows and unfollows from a profile', async () => {
  let following = false
  server.use(
    http.get('/api/users/grace', () =>
      HttpResponse.json({
        ...profileOf(grace),
        followedByMe: following,
        followerCount: following ? 1 : 0,
      }),
    ),
    http.get('/api/users/grace/tweets', () => HttpResponse.json(pageOf([]))),
    http.put('/api/users/grace/follow', () => {
      following = true
      return noContent()
    }),
    http.delete('/api/users/grace/follow', () => {
      following = false
      return noContent()
    }),
  )
  const user = renderApp('/u/grace', { as: ada })

  await user.click(await screen.findByRole('button', { name: 'Follow @grace' }))
  expect(await screen.findByRole('button', { name: 'Unfollow @grace' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: '1 follower' })).toBeInTheDocument()

  await user.click(screen.getByRole('button', { name: 'Unfollow @grace' }))
  expect(await screen.findByRole('button', { name: 'Follow @grace' })).toBeInTheDocument()
  expect(screen.getByRole('link', { name: '0 followers' })).toBeInTheDocument()
})

it('offers no follow button on your own profile', async () => {
  server.use(
    http.get('/api/users/ada', () => HttpResponse.json(profileOf(ada))),
    http.get('/api/users/ada/tweets', () => HttpResponse.json(pageOf([]))),
  )
  renderApp('/u/ada', { as: ada })

  expect(await screen.findByRole('link', { name: 'Edit profile' })).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: /follow/i })).not.toBeInTheDocument()
})

it('keeps someone you unfollow in the list, so you can change your mind', async () => {
  server.use(
    http.get('/api/users/ada/following', () => HttpResponse.json(pageOf([summaryOf(grace, true)]))),
    http.delete('/api/users/grace/follow', noContent),
  )
  const user = renderApp('/u/ada/following', { as: ada })

  await user.click(await screen.findByRole('button', { name: 'Unfollow @grace' }))

  expect(await screen.findByRole('button', { name: 'Follow @grace' })).toBeEnabled()
})

it('explains a failed follow', async () => {
  server.use(
    http.get('/api/users/ada/followers', () => HttpResponse.json(pageOf([summaryOf(grace)]))),
    http.put('/api/users/grace/follow', () => problem(404, 'Nobody uses that username.')),
  )
  const user = renderApp('/u/ada/followers', { as: ada })

  await user.click(await screen.findByRole('button', { name: 'Follow @grace' }))

  expect(await screen.findByRole('alert')).toHaveTextContent('Nobody uses that username.')
  expect(screen.getByRole('button', { name: 'Follow @grace' })).toBeEnabled()
})

it('searches once typing pauses', async () => {
  const searches: string[] = []
  server.use(
    http.get('/api/users', ({ request }) => {
      const query = new URL(request.url).searchParams.get('query')!
      searches.push(query)
      return HttpResponse.json(query === 'hop' ? [summaryOf(grace)] : [])
    }),
  )
  const user = renderApp('/search', { as: ada })

  await user.type(await screen.findByLabelText('Search people'), 'hop')
  expect(await screen.findByText('Grace Hopper')).toBeInTheDocument()
  expect(searches).toEqual(['', 'hop'])

  await user.type(screen.getByLabelText('Search people'), 'zz')
  await waitFor(() => expect(screen.getByText('Nobody found')).toBeInTheDocument())
})

it('keeps a follow made while newer search results were on their way', async () => {
  let followed = false
  let answerSearch = () => {}
  const answered = new Promise<void>((resolve) => (answerSearch = resolve))
  let searches = 0
  server.use(
    http.get('/api/users', async ({ request }) => {
      const readBeforeWaiting = [summaryOf(grace, followed)]
      const isTyped = new URL(request.url).searchParams.get('query') !== ''
      if (isTyped && searches++ === 0) await answered
      return HttpResponse.json(readBeforeWaiting)
    }),
    http.put('/api/users/grace/follow', () => {
      followed = true
      return new HttpResponse(null, { status: 204 })
    }),
  )
  const user = renderApp('/search', { as: ada })
  await screen.findByRole('button', { name: 'Follow @grace' })

  await user.type(screen.getByLabelText('Search people'), 'gra')
  await waitFor(() => expect(searches).toBe(1))
  await user.click(screen.getByRole('button', { name: 'Follow @grace' }))
  await waitFor(() => expect(followed).toBe(true))
  answerSearch()

  expect(await screen.findByRole('button', { name: 'Unfollow @grace' })).toBeInTheDocument()
})
