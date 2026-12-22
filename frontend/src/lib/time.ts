const minute = 60
const hour = 60 * minute
const day = 24 * hour

/** A short age for recent times ("5m"), and a date for anything a week old or more. */
export function formatAge(iso: string, now = new Date()) {
  const then = new Date(iso)
  const seconds = (now.getTime() - then.getTime()) / 1000

  if (seconds < minute) return 'now'
  if (seconds < hour) return `${Math.floor(seconds / minute)}m`
  if (seconds < day) return `${Math.floor(seconds / hour)}h`
  if (seconds < 7 * day) return `${Math.floor(seconds / day)}d`
  return then.toLocaleDateString('en', {
    month: 'short',
    day: 'numeric',
    year: then.getFullYear() === now.getFullYear() ? undefined : 'numeric',
  })
}

export function formatDateTime(iso: string) {
  return new Date(iso).toLocaleString('en', { dateStyle: 'medium', timeStyle: 'short' })
}

export function formatMonth(iso: string) {
  return new Date(iso).toLocaleDateString('en', { month: 'long', year: 'numeric' })
}
