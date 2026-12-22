import { Link } from 'react-router'
import { Avatar } from '@/components/Avatar'
import { TweetActions } from '@/features/tweets/TweetActions'
import { TweetImage } from '@/features/tweets/TweetImage'
import type { Tweet } from '@/features/tweets/tweets'
import { formatAge, formatDateTime } from '@/lib/time'

type TweetCardProps = {
  tweet: Tweet
  /** Where the card is on another tweet's page, which already shows what it answers. */
  inThread?: 'above' | 'below'
  onDeleted?: (tweet: Tweet) => void
}

/** A tweet in a list. Clicking anywhere but a link or button opens its own page. */
export function TweetCard({ tweet, inThread, onDeleted }: TweetCardProps) {
  const { author, replyingTo } = tweet
  const leadsToNext = inThread === 'above'

  return (
    <article
      className={`relative flex gap-3 px-4 pt-4 ${leadsToNext ? '' : 'border-b border-line pb-4'}`}
    >
      <div className="flex flex-col items-center">
        <Link to={`/u/${author.username}`} tabIndex={-1} aria-hidden className="relative z-1">
          <Avatar {...author} />
        </Link>
        {leadsToNext && <span className="mt-1 -mb-3 w-0.5 flex-1 bg-line" />}
      </div>
      <div className="min-w-0 flex-1">
        <div className="flex items-baseline gap-1.5">
          <Link
            to={`/u/${author.username}`}
            className="relative z-1 flex min-w-0 gap-1.5 hover:underline"
          >
            <span className="truncate font-bold">{author.displayName}</span>
            <span className="truncate text-muted">@{author.username}</span>
          </Link>
          <span aria-hidden className="text-muted">
            ·
          </span>
          <Link
            to={`/t/${tweet.id}`}
            className="shrink-0 text-muted after:absolute after:inset-0 hover:underline"
          >
            <span className="sr-only">Open tweet from </span>
            <time dateTime={tweet.createdAt} title={formatDateTime(tweet.createdAt)}>
              {formatAge(tweet.createdAt)}
            </time>
          </Link>
        </div>
        {replyingTo && !inThread && (
          <p className="text-sm text-muted">Replying to @{replyingTo.username}</p>
        )}
        <p className="mt-0.5 wrap-anywhere whitespace-pre-wrap">{tweet.content}</p>
        <TweetImage tweet={tweet} />
        <div className="relative z-1 mt-1 w-fit">
          <TweetActions tweet={tweet} onDeleted={onDeleted} />
        </div>
      </div>
    </article>
  )
}
