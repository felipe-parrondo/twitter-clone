import { screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { expect, it } from 'vitest'
import { ada, pageOf, profileOf, tweetBy } from '@/test/data'
import { renderApp } from '@/test/renderApp'
import { problem, server } from '@/test/server'

it('edits your profile', async () => {
  let saved = { ...ada }
  server.use(
    http.get('/api/users/ada', () => HttpResponse.json({ ...profileOf(ada), ...saved })),
    http.get('/api/users/ada/tweets', () => HttpResponse.json(pageOf([]))),
    http.put('/api/users/me', async ({ request }) => {
      saved = { ...saved, ...((await request.json()) as object) }
      return HttpResponse.json(saved)
    }),
  )
  const user = renderApp('/u/ada', { as: ada })

  await user.click(await screen.findByRole('link', { name: 'Edit profile' }))
  await user.type(screen.getByLabelText('Bio'), 'First programmer')
  await user.click(screen.getByRole('button', { name: 'Save' }))

  const profile = await screen.findByRole('region', { name: 'Profile' })
  expect(await within(profile).findByText('First programmer')).toBeInTheDocument()
})

it('loads older tweets on request, and retries when that fails', async () => {
  let attempts = 0
  server.use(
    http.get('/api/users/ada', () => HttpResponse.json(profileOf(ada))),
    http.get('/api/users/ada/tweets', ({ request }) => {
      if (!new URL(request.url).searchParams.get('cursor')) {
        return HttpResponse.json(pageOf([tweetBy(ada, 'Newer')], 'page-2'))
      }
      if (attempts++ === 0) return problem(400, 'Nope')
      return HttpResponse.json(pageOf([tweetBy(ada, 'Older')]))
    }),
  )
  const user = renderApp('/u/ada', { as: ada })

  await user.click(await screen.findByRole('button', { name: 'Load more' }))
  expect(await screen.findByText('The next page didn’t load.')).toBeInTheDocument()
  expect(screen.getByText('Newer')).toBeInTheDocument()

  await user.click(screen.getByRole('button', { name: 'Load more' }))
  expect(await screen.findByText('Older')).toBeInTheDocument()
  expect(screen.getByText('You’ve reached the end.')).toBeInTheDocument()
})

it('says when a user does not exist', async () => {
  server.use(http.get('/api/users/nobody', () => problem(404, 'Nobody uses that username.')))
  renderApp('/u/nobody', { as: ada })

  expect(await screen.findByRole('alert')).toHaveTextContent('Nobody uses that username.')
})
