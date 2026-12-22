import { screen } from '@testing-library/react'
import { http, HttpResponse } from 'msw'
import { expect, it } from 'vitest'
import { ada } from '@/test/data'
import { renderApp } from '@/test/renderApp'
import { problem, server } from '@/test/server'

it('sends visitors to the login page and logs them in', async () => {
  let request: Request | undefined
  server.use(
    http.post('/api/auth/login', async ({ request: received }) => {
      request = received.clone()
      return HttpResponse.json(ada)
    }),
  )
  const user = renderApp('/')

  await user.type(await screen.findByLabelText('Email'), 'ada@example.com')
  await user.type(screen.getByLabelText('Password'), 'correct horse')
  await user.click(screen.getByRole('button', { name: 'Log in' }))

  expect(await screen.findByRole('heading', { name: 'Home' })).toBeInTheDocument()
  expect(await request?.json()).toEqual({ email: 'ada@example.com', password: 'correct horse' })
  expect(request?.headers.get('X-XSRF-TOKEN')).toBe('test-token')
})

it('explains a failed login and keeps what was typed', async () => {
  server.use(http.post('/api/auth/login', () => problem(401, 'Wrong email or password.')))
  const user = renderApp('/login')

  await user.type(await screen.findByLabelText('Email'), 'ada@example.com')
  await user.type(screen.getByLabelText('Password'), 'wrong horse')
  await user.click(screen.getByRole('button', { name: 'Log in' }))

  expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password.')
  expect(screen.getByLabelText('Email')).toHaveValue('ada@example.com')
})

it('registers a new account', async () => {
  let body: unknown
  server.use(
    http.post('/api/auth/register', async ({ request }) => {
      body = await request.json()
      return HttpResponse.json(ada, { status: 201 })
    }),
  )
  const user = renderApp('/register')

  await user.type(await screen.findByLabelText('Name'), 'Ada Lovelace')
  await user.type(screen.getByLabelText('Username'), 'ada')
  await user.type(screen.getByLabelText('Email'), 'ada@example.com')
  await user.type(screen.getByLabelText('Password'), 'correct horse')
  await user.click(screen.getByRole('button', { name: 'Create account' }))

  expect(await screen.findByRole('heading', { name: 'Home' })).toBeInTheDocument()
  expect(body).toEqual({
    displayName: 'Ada Lovelace',
    username: 'ada',
    email: 'ada@example.com',
    password: 'correct horse',
  })
})

it('shows registration errors next to the fields they belong to', async () => {
  server.use(
    http.post('/api/auth/register', () =>
      problem(409, 'That account already exists.', { username: 'This username is taken' }),
    ),
  )
  const user = renderApp('/register')

  await user.click(await screen.findByRole('button', { name: 'Create account' }))

  expect(await screen.findByText('This username is taken')).toBeInTheDocument()
  expect(screen.getByLabelText('Username')).toHaveAccessibleDescription('This username is taken')
  expect(screen.getByLabelText('Username')).toBeInvalid()
  expect(screen.getByLabelText('Email')).toBeValid()
})

it('keeps logged-in users away from the login page, and logs them out', async () => {
  server.use(http.post('/api/auth/logout', () => new HttpResponse(null, { status: 204 })))
  const user = renderApp('/login', { as: ada })

  expect(await screen.findByRole('heading', { name: 'Home' })).toBeInTheDocument()
  await user.click(screen.getByRole('button', { name: 'Log out' }))

  expect(await screen.findByRole('button', { name: 'Log in' })).toBeInTheDocument()
})
