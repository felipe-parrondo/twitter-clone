import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const webPort = '4173'

export const stackUrl = `http://localhost:${webPort}`

/** Runs Docker Compose under its own project name, so it never touches your development data. */
export function compose(...args: string[]) {
  execFileSync('docker', ['compose', '--project-name', 'chirp-e2e', ...args], {
    cwd: fileURLToPath(new URL('..', import.meta.url)),
    env: { ...process.env, WEB_PORT: webPort, POSTGRES_PORT: '55432' },
    stdio: 'inherit',
  })
}
