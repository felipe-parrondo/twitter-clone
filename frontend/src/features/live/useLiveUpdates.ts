import { type QueryClient, useQueryClient } from '@tanstack/react-query'
import { useEffect } from 'react'
import { refreshNotifications } from '@/features/notifications/notifications'
import { announceTweet, checkForNewTweets } from '@/features/tweets/tweets'

const retryAfter = 10_000

/**
 * Listens for news from the API while the app is on screen. Hidden tabs hang up, because browsers
 * allow only a few connections to each site.
 */
export function useLiveUpdates() {
  const queryClient = useQueryClient()

  useEffect(() => {
    const line = createLine(queryClient)
    const follow = () => (document.hidden ? line.hangUp() : line.connect())

    follow()
    document.addEventListener('visibilitychange', follow)
    return () => {
      document.removeEventListener('visibilitychange', follow)
      line.hangUp()
    }
  }, [queryClient])
}

function createLine(queryClient: QueryClient) {
  let source: EventSource | undefined
  let retry: number | undefined
  let missedSome = false

  function connect() {
    if (source) return
    source = new EventSource('/api/events')
    source.addEventListener('open', () => {
      if (!missedSome) return
      missedSome = false
      void refreshNotifications(queryClient)
      void checkForNewTweets(queryClient)
    })
    source.addEventListener('tweet', (event) => announceTweet(queryClient, Number(event.data)))
    source.addEventListener('notifications', () => void refreshNotifications(queryClient))
    source.addEventListener('error', () => {
      missedSome = true
      // Browsers reconnect after a lost connection, but give up once the server answers with an error.
      if (source?.readyState !== EventSource.CLOSED) return
      hangUp()
      retry = window.setTimeout(connect, retryAfter)
      void refreshNotifications(queryClient) // leads to the login page if the session has ended
    })
  }

  function hangUp() {
    window.clearTimeout(retry)
    source?.close()
    source = undefined
    missedSome = true
  }

  return { connect, hangUp }
}
