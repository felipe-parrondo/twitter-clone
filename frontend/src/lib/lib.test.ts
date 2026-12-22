import { expect, it } from 'vitest'
import { countCharacters } from '@/lib/text'
import { formatAge } from '@/lib/time'

it('counts an emoji as one character', () => {
  expect(countCharacters('héllo 🐦')).toBe(7)
})

it.each([
  ['2026-06-15T12:00:00', 'now'],
  ['2026-06-15T12:00:30', 'now'], // the server's clock may be slightly ahead
  ['2026-06-15T11:58:30', '1m'],
  ['2026-06-15T11:00:00', '1h'],
  ['2026-06-14T12:00:01', '23h'],
  ['2026-06-09T12:00:00', '6d'],
  ['2026-06-08T12:00:00', 'Jun 8'],
  ['2025-12-31T12:00:00', 'Dec 31, 2025'],
])('describes %s as %s', (time, expected) => {
  expect(formatAge(time, new Date('2026-06-15T12:00:00'))).toBe(expected)
})
