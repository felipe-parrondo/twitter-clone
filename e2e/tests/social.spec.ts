import { expect, test } from '@playwright/test'
import { newPerson, register, tweet } from './people.ts'

test('follow someone, read and like their tweet, and let them know', async ({
  page: ada,
  browser,
  contextOptions,
}) => {
  const grace = newPerson('Grace')
  const gracePage = await (await browser.newContext(contextOptions)).newPage()
  await register(gracePage, grace)
  await tweet(gracePage, 'A ship in port is safe 🚢')

  await register(ada, newPerson('Ada'))
  await expect(ada.getByText('Your timeline is empty')).toBeVisible()

  await ada.getByRole('link', { name: 'Search', exact: true }).click()
  await ada.getByLabel('Search people').fill(grace.username)
  await ada.getByRole('button', { name: `Follow @${grace.username}`, exact: true }).click()
  await expect(ada.getByRole('button', { name: `Unfollow @${grace.username}` })).toBeVisible()

  await ada.getByRole('link', { name: 'Home', exact: true }).click()
  const theTweet = ada.getByRole('article').filter({ hasText: 'A ship in port is safe 🚢' })
  await theTweet.getByRole('button', { name: 'Like, 0 likes' }).click()
  await expect(theTweet.getByRole('button', { name: 'Like, 1 like' })).toBeVisible()

  await ada.reload()
  await expect(
    theTweet.getByRole('button', { name: 'Like, 1 like' }),
    'the like was saved',
  ).toBeVisible()

  // Without reloading: Grace's page hears about it by itself.
  await gracePage.getByRole('link', { name: 'Notifications, 2 new' }).click()
  await expect(gracePage.getByText('Ada liked your tweet')).toBeVisible()
  await expect(gracePage.getByText('Ada followed you')).toBeVisible()
  await expect(gracePage.getByRole('link', { name: 'Notifications', exact: true })).toBeVisible()
})

test('edit your profile, then delete a tweet', async ({ page }) => {
  await register(page, newPerson('Alan'))
  await tweet(page, 'I will regret this')

  await page.getByRole('link', { name: 'Profile', exact: true }).click()
  await page.getByRole('link', { name: 'Edit profile' }).click()
  await page.getByLabel('Bio').fill('Codebreaker')
  await page.getByRole('button', { name: 'Save' }).click()
  await expect(page.getByRole('region', { name: 'Profile' })).toContainText('Codebreaker')

  await page.getByRole('button', { name: 'Delete tweet' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Delete' }).click()
  await expect(page.getByText('I will regret this')).toBeHidden()
  await expect(page.getByText('No tweets yet')).toBeVisible()
})

test('no page scrolls sideways', async ({ page }) => {
  const person = newPerson('Wide')
  await register(page, person)
  await tweet(page, 'w'.repeat(280))
  const thread = await page.getByRole('link', { name: /^Open tweet/ }).getAttribute('href')

  for (const path of [
    '/',
    '/search',
    '/notifications',
    `/u/${person.username}`,
    '/settings/profile',
    thread!,
  ]) {
    await page.goto(path)
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    )
    expect(overflow, path).toBe(0)
  }
})
