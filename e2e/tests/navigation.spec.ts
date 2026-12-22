import { expect, test } from '@playwright/test'
import { newPerson, register, tweet } from './people.ts'

test('pages open at the top, and going back returns to the same place', async ({ page }) => {
  const person = newPerson('Ada')
  await register(page, person)
  for (const text of ['one', 'two', 'three', 'four', 'five', 'six']) {
    await tweet(page, `${text}\n`.repeat(12))
  }
  const scrollY = () => page.evaluate(() => window.scrollY)
  const openProfile = () => page.getByRole('link', { name: 'Profile', exact: true }).click()

  // The second visit is the one that matters: the page is ready at once, at its full height.
  await openProfile()
  await expect(page.getByRole('region', { name: 'Profile' })).toBeVisible()
  await expect(page.getByRole('article')).toHaveCount(6)
  await page.getByRole('link', { name: 'Home', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Home' })).toBeVisible()

  await page.evaluate(() => window.scrollTo(0, 900))
  await openProfile()
  await expect(page.getByRole('region', { name: 'Profile' })).toBeVisible()
  await expect.poll(scrollY).toBe(0)

  await page.goBack()
  await expect(page.getByRole('heading', { name: 'Home' })).toBeVisible()
  await expect.poll(scrollY).toBe(900)
})
