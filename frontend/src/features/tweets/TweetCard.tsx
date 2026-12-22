import { Heart, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { Avatar } from '@/components/Avatar'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { useAccount } from '@/features/auth/session'
import { type Tweet, useDeleteTweet, useSetLiked } from '@/features/tweets/tweets'
import { formatAge, formatDateTime } from '@/lib/time'

export function TweetCard({ tweet }: { tweet: Tweet }) {
  const { author } = tweet
  const isMine = useAccount().username === author.username

  return (
    <article className="flex gap-3 border-b border-line p-4">
      <Link to={`/u/${author.username}`} tabIndex={-1} aria-hidden className="h-fit">
        <Avatar {...author} />
      </Link>
      <div className="min-w-0 flex-1">
        <div className="flex items-baseline gap-1.5">
          <Link to={`/u/${author.username}`} className="flex min-w-0 gap-1.5 hover:underline">
            <span className="truncate font-bold">{author.displayName}</span>
            <span className="truncate text-muted">@{author.username}</span>
          </Link>
          <span aria-hidden className="text-muted">
            ·
          </span>
          <time
            dateTime={tweet.createdAt}
            title={formatDateTime(tweet.createdAt)}
            className="shrink-0 text-muted"
          >
            {formatAge(tweet.createdAt)}
          </time>
        </div>
        <p className="mt-0.5 wrap-anywhere whitespace-pre-wrap">{tweet.content}</p>
        <div className="mt-1 -ml-2.5 flex items-center gap-4">
          <LikeButton tweet={tweet} />
          {isMine && <DeleteButton tweet={tweet} />}
        </div>
      </div>
    </article>
  )
}

function LikeButton({ tweet }: { tweet: Tweet }) {
  const setLiked = useSetLiked(tweet.id)
  const { likedByMe, likeCount } = tweet

  return (
    <>
      <button
        type="button"
        aria-pressed={likedByMe}
        aria-label={`Like, ${likeCount} ${likeCount === 1 ? 'like' : 'likes'}`}
        onClick={() => setLiked.mutate(!likedByMe)}
        className={`flex h-10 min-w-10 items-center gap-1.5 rounded-full px-2.5 tabular-nums hover:bg-canvas hover:text-like ${likedByMe ? 'text-like' : 'text-muted'}`}
      >
        <Heart aria-hidden className={`size-4.5 ${likedByMe ? 'fill-current' : ''}`} />
        {likeCount}
      </button>
      {setLiked.error && (
        <p role="alert" className="text-sm text-danger">
          {setLiked.error.message}
        </p>
      )}
    </>
  )
}

function DeleteButton({ tweet }: { tweet: Tweet }) {
  const [isConfirming, setIsConfirming] = useState(false)
  const deleteTweet = useDeleteTweet()

  return (
    <>
      <button
        type="button"
        aria-label="Delete tweet"
        disabled={deleteTweet.isPending}
        onClick={() => setIsConfirming(true)}
        className="grid size-10 place-items-center rounded-full text-muted hover:bg-canvas hover:text-danger disabled:opacity-50"
      >
        <Trash2 aria-hidden className="size-4.5" />
      </button>
      {deleteTweet.error && (
        <p role="alert" className="text-sm text-danger">
          {deleteTweet.error.message}
        </p>
      )}
      {isConfirming && (
        <ConfirmDialog
          title="Delete this tweet?"
          detail="It will disappear for everyone, and you can’t get it back."
          confirmLabel="Delete"
          onConfirm={() => deleteTweet.mutate(tweet)}
          onClose={() => setIsConfirming(false)}
        />
      )}
    </>
  )
}
