import type { Tweet } from '@/features/tweets/tweets'

/** The image attached to a tweet, if it has one. */
export function TweetImage({ tweet }: { tweet: Tweet }) {
  if (!tweet.image) return null
  const { url, width, height } = tweet.image

  return (
    <img
      src={url}
      width={width}
      height={height}
      alt={`Attached by ${tweet.author.displayName}`}
      loading="lazy"
      className="mt-2 h-auto max-h-120 w-auto max-w-full rounded-2xl border border-line bg-canvas"
    />
  )
}
