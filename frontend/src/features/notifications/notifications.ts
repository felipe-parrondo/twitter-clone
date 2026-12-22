import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/lib/api'
import { useCursorList } from '@/lib/pages'

export type Notification = {
  id: number
  type: 'FOLLOW' | 'LIKE' | 'REPLY'
  createdAt: string
  read: boolean
  actor: { username: string; displayName: string }
  /** The tweet that was liked, or the reply itself. A follow has none. */
  tweetId: number | null
  tweetContent: string | null
}

const listKey = ['notifications'] as const
const unreadKey = ['unreadNotifications'] as const
const checkEvery = 30_000

export function useNotifications() {
  return useCursorList<Notification>(listKey, '/api/notifications')
}

/** How many notifications are unread, checked regularly while the app is on screen. */
export function useUnreadCount() {
  const { data } = useQuery({
    queryKey: unreadKey,
    queryFn: () => api<{ count: number }>('/api/notifications/unread-count'),
    refetchInterval: checkEvery,
  })
  return data?.count ?? 0
}

/** Marks everything up to the newest one shown, so later arrivals stay unread. */
export function useMarkRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (newestSeenId: number) =>
      api('/api/notifications/read', { method: 'POST', body: { newestSeenId } }),
    onSuccess: () => {
      // The list on screen keeps its highlights; it is fetched again on the next visit.
      void queryClient.invalidateQueries({ queryKey: listKey, refetchType: 'none' })
      return queryClient.invalidateQueries({ queryKey: unreadKey })
    },
  })
}
