import { expect, type Page } from '@playwright/test'

export type Person = { name: string; username: string; email: string; password: string }

/** Someone nobody has registered yet, however often the tests run against the same database. */
export function newPerson(name: string): Person {
  const username = `${name.slice(0, 3)}_${crypto.randomUUID().slice(0, 8)}`.toLowerCase()
  return { name, username, email: `${username}@example.com`, password: 'correct horse battery' }
}

export async function register(page: Page, person: Person) {
  await page.goto('/register')
  await page.getByLabel('Name', { exact: true }).fill(person.name)
  await page.getByLabel('Username').fill(person.username)
  await page.getByLabel('Email').fill(person.email)
  await page.getByLabel('Password').fill(person.password)
  await page.getByRole('button', { name: 'Create account' }).click()
  await expect(page.getByRole('heading', { name: 'Home' })).toBeVisible()
}

export async function logIn(page: Page, { email, password }: Pick<Person, 'email' | 'password'>) {
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: 'Log in' }).click()
}

/** Phones have a separate page for writing. */
export async function tweet(page: Page, text: string) {
  await page.goto('/')
  const composeLink = page.getByRole('link', { name: 'Write a tweet' })
  await expect(page.getByRole('heading', { name: 'Home' })).toBeVisible()
  if (await composeLink.isVisible()) await composeLink.click()
  await page.getByLabel('What’s happening?').fill(text)
  await page.getByRole('button', { name: 'Tweet', exact: true }).click()
  await expect(page.getByRole('article').filter({ hasText: text })).toBeVisible()
}
