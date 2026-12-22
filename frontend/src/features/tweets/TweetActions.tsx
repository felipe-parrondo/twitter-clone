import { Heart, MessageCircle, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { useAccount } from '@/features/auth/session'
import { type Tweet, useDeleteTweet, useSetLiked } from '@/features/tweets/tweets'

type TweetActionsProps = { tweet: Tweet; onDeleted?: (tweet: Tweet) => void }

/** The row of buttons under a tweet. */
export function TweetActions({ tweet, onDeleted }: TweetActionsProps) {
  const isMine = useAccount().username === tweet.author.username

  return (
    <div className="-ml-2.5 flex items-center gap-4">
      <ReplyLink tweet={tweet} />
      <LikeButton tweet={tweet} />
      {isMine && <DeleteButton tweet={tweet} onDeleted={onDeleted} />}
    </div>
  )
}

function ReplyLink({ tweet }: { tweet: Tweet }) {
  const { id, replyCount } = tweet

  return (
    <Link
      to={`/t/${id}`}
      state={{ writeReply: true }}
      aria-label={`Reply, ${replyCount} ${replyCount === 1 ? 'reply' : 'replies'}`}
      className="flex h-10 min-w-10 items-center gap-1.5 rounded-full px-2.5 text-muted tabular-nums hover:bg-canvas hover:text-accent"
    >
      <MessageCircle aria-hidden className="size-4.5" />
      {replyCount}
    </Link>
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

function DeleteButton({ tweet, onDeleted }: TweetActionsProps) {
  const [isConfirming, setIsConfirming] = useState(false)
  const deleteTweet = useDeleteTweet(onDeleted)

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
          detail={
            tweet.replyCount > 0
              ? 'It will disappear for everyone, along with the replies to it. You can’t get them back.'
              : 'It will disappear for everyone, and you can’t get it back.'
          }
          confirmLabel="Delete"
          onConfirm={() => deleteTweet.mutate(tweet)}
          onClose={() => setIsConfirming(false)}
        />
      )}
    </>
  )
}
