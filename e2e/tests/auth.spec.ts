import { expect, test } from '@playwright/test'
import { logIn, newPerson, register } from './people.ts'

test('register, log out, and log back in', async ({ page }) => {
  const ada = newPerson('Ada')

  await register(page, ada)
  await page.reload()
  await expect(
    page.getByRole('heading', { name: 'Home' }),
    'the session survives a reload',
  ).toBeVisible()

  await page.getByRole('button', { name: 'Log out' }).click()
  await expect(page.getByRole('button', { name: 'Log in' })).toBeVisible()

  await page.goto('/notifications')
  await expect(page, 'visitors are sent to log in').toHaveURL('/login')
  await logIn(page, { ...ada, password: 'not my password' })
  await expect(page.getByRole('alert')).toHaveText('Wrong email or password.')

  await logIn(page, ada)
  await expect(page, 'and then returned to where they were going').toHaveURL('/notifications')
  await expect(page.getByRole('heading', { name: 'Notifications' })).toBeVisible()
})

test('registration explains what to fix', async ({ page }) => {
  await page.goto('/register')
  await page.getByLabel('Username').fill('no spaces!')
  await page.getByRole('button', { name: 'Create account' }).click()

  await expect(page.getByLabel('Username')).toHaveAccessibleDescription(
    'Use 3 to 15 letters, numbers or underscores',
  )
  await expect(page.getByLabel('Email')).toHaveAccessibleDescription('Enter your email')
})

test('the seeded account in the README has a timeline that keeps loading', async ({ page }) => {
  test.skip(Boolean(process.env.BASE_URL), 'needs freshly seeded data')

  await page.goto('/login')
  await logIn(page, { email: 'lucia@chirp.test', password: 'chirp-demo-2026' })

  const tweets = page.getByRole('article')
  await expect(tweets).toHaveCount(20)
  await tweets.last().scrollIntoViewIfNeeded()
  await expect(tweets).toHaveCount(40)
})
