import { Heart, UserRoundPlus } from 'lucide-react'
import { useEffect } from 'react'
import { Link } from 'react-router'
import { InfiniteList } from '@/components/InfiniteList'
import { PageHeader } from '@/components/PageHeader'
import { EmptyState } from '@/components/states'
import {
  type Notification,
  useMarkRead,
  useNotifications,
} from '@/features/notifications/notifications'
import { formatAge, formatDateTime } from '@/lib/time'

export function NotificationsPage() {
  const notifications = useNotifications()
  const { mutate: markRead } = useMarkRead()

  const items = notifications.data?.pages.flatMap((page) => page.items) ?? []
  const newestUnreadId = Math.max(0, ...items.filter((item) => !item.read).map((item) => item.id))

  useEffect(() => {
    if (newestUnreadId > 0) markRead(newestUnreadId)
  }, [newestUnreadId, markRead])

  return (
    <>
      <PageHeader title="Notifications" />
      <InfiniteList
        query={notifications}
        getKey={(notification) => notification.id}
        renderItem={(notification) => <NotificationRow notification={notification} />}
        empty={
          <EmptyState title="Nothing yet">
            When someone follows you or likes a tweet of yours, you’ll hear about it here.
          </EmptyState>
        }
      />
    </>
  )
}

function NotificationRow({ notification }: { notification: Notification }) {
  const { type, actor, read, createdAt, tweetContent } = notification

  return (
    <article className={`flex gap-4 border-b border-line p-4 ${read ? '' : 'bg-accent-soft'}`}>
      {type === 'LIKE' ? (
        <Heart aria-hidden className="size-6 shrink-0 fill-current text-like" />
      ) : (
        <UserRoundPlus aria-hidden className="size-6 shrink-0 text-accent" />
      )}
      <div className="min-w-0 flex-1">
        <p className="wrap-anywhere">
          {!read && <span className="sr-only">New: </span>}
          <Link to={`/u/${actor.username}`} className="font-bold hover:underline">
            {actor.displayName}
          </Link>{' '}
          {type === 'LIKE' ? 'liked your tweet' : 'followed you'}
        </p>
        {tweetContent && (
          <p className="mt-1 line-clamp-2 wrap-anywhere text-muted">{tweetContent}</p>
        )}
      </div>
      <time dateTime={createdAt} title={formatDateTime(createdAt)} className="shrink-0 text-muted">
        {formatAge(createdAt)}
      </time>
    </article>
  )
}
