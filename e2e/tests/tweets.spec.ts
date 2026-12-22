import { type Browser, type BrowserContextOptions, expect, type Page, test } from '@playwright/test'
import { newPerson, register, tweet } from './people.ts'

/** Two people, each with their own browser. The first follows the second. */
async function adaFollowsGrace(ada: Page, browser: Browser, options: BrowserContextOptions) {
  const grace = newPerson('Grace')
  const gracePage = await (await browser.newContext(options)).newPage()
  await register(gracePage, grace)

  await register(ada, newPerson('Ada'))
  await ada.goto(`/u/${grace.username}`)
  // Not the button in the suggestions, which may include Grace too.
  const profile = ada.getByRole('region', { name: 'Profile' })
  await profile.getByRole('button', { name: `Follow @${grace.username}`, exact: true }).click()
  await expect(profile.getByRole('button', { name: `Unfollow @${grace.username}` })).toBeVisible()
  return { gracePage, grace }
}

test('new tweets arrive by themselves', async ({ page: ada, browser, contextOptions }) => {
  const { gracePage } = await adaFollowsGrace(ada, browser, contextOptions)
  await ada.getByRole('link', { name: 'Home', exact: true }).click()
  await expect(ada.getByText('Your timeline is empty')).toBeVisible()

  await tweet(gracePage, 'Hot off the press')

  await ada.getByRole('button', { name: 'Show new tweets' }).click()
  await expect(ada.getByText('Hot off the press')).toBeVisible()
  await expect(ada.getByRole('button', { name: 'Show new tweets' })).toBeHidden()
})

test('hold a conversation', async ({ page: ada, browser, contextOptions }) => {
  const { gracePage, grace } = await adaFollowsGrace(ada, browser, contextOptions)
  await tweet(gracePage, 'Tea or coffee?')

  await ada.goto('/')
  await ada.getByRole('article').filter({ hasText: 'Tea or coffee?' }).click()
  await ada.getByLabel(`Reply to @${grace.username}`).fill('Tea, always')
  await ada.getByRole('button', { name: 'Reply', exact: true }).click()
  await expect(ada.getByRole('article').filter({ hasText: 'Tea, always' })).toBeVisible()
  await expect(ada.getByRole('link', { name: 'Reply, 1 reply' })).toBeVisible()

  await gracePage.getByRole('link', { name: 'Notifications, 2 new' }).click()
  await gracePage.getByRole('link', { name: 'replied to your tweet' }).click()
  await expect(gracePage.getByRole('heading', { name: 'Tweet' })).toBeVisible()
  await expect(gracePage.getByRole('article')).toHaveText([/Tea or coffee\?/, /Tea, always/])
})

test('tweet a photo', async ({ page }) => {
  await register(page, newPerson('Ansel'))
  await page.goto('/compose')
  await page.getByLabel('Add an image').setInputFiles({
    name: 'photo.jpg',
    mimeType: 'image/jpeg',
    buffer: await largePhoto(page),
  })
  await expect(page.getByAltText('Your attachment')).toBeVisible()
  await page.getByRole('button', { name: 'Tweet', exact: true }).click()

  const image = page.getByAltText('Attached by Ansel')
  await expect(image).toBeVisible()
  await image.scrollIntoViewIfNeeded()
  const size = () =>
    image.evaluate((element: HTMLImageElement) => [element.naturalWidth, element.naturalHeight])
  await expect.poll(size, 'made smaller, and served by the API').toEqual([1600, 1067])
  expect((await image.boundingBox())!.width).toBeLessThanOrEqual(page.viewportSize()!.width)
})

/** Noise hardly compresses, so this is over 5 MB, like the photos that phones take. */
async function largePhoto(page: Page) {
  const base64 = await page.evaluate(() => {
    const canvas = document.createElement('canvas')
    canvas.width = 3000
    canvas.height = 2000
    const context = canvas.getContext('2d')!
    const pixels = context.createImageData(canvas.width, canvas.height)
    for (let i = 0; i < pixels.data.length; i++) {
      pixels.data[i] = i % 4 === 3 ? 255 : Math.random() * 255
    }
    context.putImageData(pixels, 0, 0)
    return canvas.toDataURL('image/jpeg', 1).split(',')[1]
  })
  const photo = Buffer.from(base64, 'base64')
  expect(photo.byteLength).toBeGreaterThan(5 * 1024 * 1024)
  return photo
}
