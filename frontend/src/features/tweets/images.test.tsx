import { screen, waitFor } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { expect, it } from 'vitest'
import type { Tweet } from '@/features/tweets/tweets'
import { ada, pageOf, tweetBy } from '@/test/data'
import { renderApp } from '@/test/renderApp'
import { problem, server } from '@/test/server'

const photo = new File(['pixels'], 'photo.png', { type: 'image/png' })

it('posts an image without any text, after making it smaller', async () => {
  const stored: Tweet[] = []
  let image: File | undefined
  server.use(
    http.get('/api/timeline', () => HttpResponse.json(pageOf(stored))),
    http.post('/api/tweets', async ({ request }) => {
      image = (await request.formData()).get('image') as File
      stored.unshift({
        ...tweetBy(ada, ''),
        image: { url: '/api/tweets/1/image', width: 1600, height: 800 },
      })
      return HttpResponse.json(stored[0], { status: 201 })
    }),
  )
  const user = renderApp('/', { as: ada })
  const button = await screen.findByRole('button', { name: 'Tweet' })
  expect(button).toBeDisabled()

  await user.upload(screen.getByLabelText('Add an image'), photo)
  expect(await screen.findByAltText('Your attachment')).toBeInTheDocument()
  await user.click(button)

  const posted = await screen.findByAltText('Attached by Ada Lovelace')
  expect(posted).toHaveAttribute('src', '/api/tweets/1/image')
  expect(posted).toHaveAttribute('width', '1600')
  expect(image?.type).toBe('image/jpeg')
  expect(await image?.text()).toBe('1600x800')
  await waitFor(() => expect(screen.queryByAltText('Your attachment')).not.toBeInTheDocument())
})

it('lets you change your mind about an image', async () => {
  const user = renderApp('/', { as: ada })

  await user.upload(await screen.findByLabelText('Add an image'), photo)
  await user.click(await screen.findByRole('button', { name: 'Remove image' }))

  expect(screen.queryByAltText('Your attachment')).not.toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Tweet' })).toBeDisabled()
})

it('explains a file that cannot be opened, and one the API refuses', async () => {
  server.use(
    http.post('/api/tweets', () =>
      problem(400, 'Some fields need your attention.', { image: 'Choose a JPEG or PNG image' }),
    ),
  )
  const user = renderApp('/', { as: ada })

  await user.upload(
    await screen.findByLabelText('Add an image'),
    new File(['?'], 'broken.png', { type: 'image/png' }),
  )
  expect(await screen.findByRole('alert')).toHaveTextContent('That file can’t be opened')

  await user.upload(screen.getByLabelText('Add an image'), photo)
  await screen.findByAltText('Your attachment')
  expect(screen.queryByRole('alert')).not.toBeInTheDocument()

  await user.click(screen.getByRole('button', { name: 'Tweet' }))
  expect(await screen.findByRole('alert')).toHaveTextContent('Choose a JPEG or PNG image')
  expect(screen.getByAltText('Your attachment')).toBeInTheDocument()
})
