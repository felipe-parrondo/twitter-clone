import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { Avatar } from '@/components/Avatar'
import { InfiniteList } from '@/components/InfiniteList'
import { PageHeader } from '@/components/PageHeader'
import { EmptyState, ErrorState, Spinner } from '@/components/states'
import { TweetActions } from '@/features/tweets/TweetActions'
import { TweetCard } from '@/features/tweets/TweetCard'
import { TweetComposer } from '@/features/tweets/TweetComposer'
import { TweetImage } from '@/features/tweets/TweetImage'
import { type Tweet, useReplies, useThread } from '@/features/tweets/tweets'
import { formatDateTime } from '@/lib/time'

/** One tweet: the conversation that led to it above, and the replies to it below. */
export function ThreadPage() {
  const thread = useThread(Number(useParams().id))
  const { state } = useLocation()
  const navigate = useNavigate()

  // Deleting a tweet deletes everything under it, so go to what is left of the conversation.
  function leave({ replyingTo }: Tweet) {
    void navigate(replyingTo ? `/t/${replyingTo.id}` : '/', { replace: true })
  }

  return (
    <>
      <PageHeader title="Tweet" />
      {thread.isPending && <Spinner label="Loading tweet" />}
      {thread.isError && <ErrorState error={thread.error} onRetry={thread.refetch} />}
      {thread.data && (
        <>
          {thread.data.ancestors.map((tweet) => (
            <TweetCard key={tweet.id} tweet={tweet} inThread="above" onDeleted={leave} />
          ))}
          <MainTweet tweet={thread.data.tweet} onDeleted={leave} />
          <TweetComposer
            key={thread.data.tweet.id}
            replyingTo={thread.data.tweet}
            autoFocus={(state as { writeReply?: boolean } | null)?.writeReply}
          />
          <Replies tweet={thread.data.tweet} />
        </>
      )}
    </>
  )
}

function MainTweet({ tweet, onDeleted }: { tweet: Tweet; onDeleted: (tweet: Tweet) => void }) {
  const { author } = tweet

  return (
    <article className="flex flex-col gap-3 border-b border-line px-4 pt-4 pb-2">
      <Link to={`/u/${author.username}`} className="group flex items-center gap-3">
        <Avatar {...author} />
        <span className="min-w-0">
          <span className="block truncate font-bold group-hover:underline">
            {author.displayName}
          </span>
          <span className="block truncate text-muted">@{author.username}</span>
        </span>
      </Link>
      {tweet.content && (
        <p className="text-xl wrap-anywhere whitespace-pre-wrap">{tweet.content}</p>
      )}
      <TweetImage tweet={tweet} />
      <time dateTime={tweet.createdAt} className="text-sm text-muted">
        {formatDateTime(tweet.createdAt)}
      </time>
      <TweetActions tweet={tweet} onDeleted={onDeleted} />
    </article>
  )
}

function Replies({ tweet }: { tweet: Tweet }) {
  return (
    <InfiniteList
      query={useReplies(tweet.id)}
      getKey={(reply) => reply.id}
      renderItem={(reply) => <TweetCard tweet={reply} inThread="below" />}
      empty={
        <EmptyState title="No replies yet">
          Be the first to answer @{tweet.author.username}.
        </EmptyState>
      }
    />
  )
}
