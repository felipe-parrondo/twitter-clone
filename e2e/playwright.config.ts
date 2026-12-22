import { defineConfig, devices } from '@playwright/test'
import { stackUrl } from './stack.ts'

/**
 * Tests run against their own copy of the Docker stack, on its own port and with its own database.
 * Set BASE_URL to test an app that is already running instead.
 */
const baseURL = process.env.BASE_URL

export default defineConfig({
  testDir: './tests',
  fullyParallel: true,
  timeout: 60_000, // the first page load after a cold start can be slow
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  ...(!baseURL && { globalSetup: './startStack.ts', globalTeardown: './stopStack.ts' }),
  use: {
    baseURL: baseURL ?? stackUrl,
    trace: 'retain-on-failure',
  },
  projects: [
    { name: 'phone', use: devices['Pixel 7'] },
    {
      name: 'tablet',
      use: { ...devices['Desktop Chrome'], viewport: { width: 768, height: 1024 } },
    },
    {
      name: 'desktop',
      use: { ...devices['Desktop Chrome'], viewport: { width: 1280, height: 800 } },
    },
  ],
})
