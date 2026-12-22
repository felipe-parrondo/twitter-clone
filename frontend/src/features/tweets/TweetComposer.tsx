import { type SubmitEvent, useState } from 'react'
import { Avatar } from '@/components/Avatar'
import { Button } from '@/components/Button'
import { useAccount } from '@/features/auth/session'
import { maxTweetLength, type Tweet, useCreateTweet } from '@/features/tweets/tweets'
import { countCharacters } from '@/lib/text'

type TweetComposerProps = {
  /** Makes this a reply. */
  replyingTo?: Tweet
  autoFocus?: boolean
  onPosted?: () => void
}

export function TweetComposer({ replyingTo, autoFocus, onPosted }: TweetComposerProps) {
  const [content, setContent] = useState('')
  const account = useAccount()
  const createTweet = useCreateTweet(replyingTo)

  const length = countCharacters(content.trim())
  const remaining = maxTweetLength - length
  const prompt = replyingTo ? `Reply to @${replyingTo.author.username}` : 'What’s happening?'

  function submit(event: SubmitEvent) {
    event.preventDefault()
    createTweet.mutate(content, {
      onSuccess: () => {
        setContent('')
        onPosted?.()
      },
    })
  }

  return (
    <form onSubmit={submit} className="flex gap-3 border-b border-line p-4">
      <Avatar {...account} />
      <div className="flex min-w-0 flex-1 flex-col gap-3">
        <textarea
          aria-label={prompt}
          placeholder={prompt}
          rows={2}
          autoFocus={autoFocus}
          value={content}
          onChange={(e) => setContent(e.target.value)}
          className="field-sizing-content max-h-72 min-h-14 w-full resize-none bg-transparent py-1.5 text-lg outline-none placeholder:text-muted"
        />
        {createTweet.error && (
          <p role="alert" className="text-sm font-medium text-danger">
            {createTweet.error.message}
          </p>
        )}
        <div className="flex items-center justify-end gap-4">
          <span
            aria-live={remaining <= 20 ? 'polite' : 'off'}
            className={`text-sm tabular-nums ${remaining < 0 ? 'font-bold text-danger' : 'text-muted'}`}
          >
            {remaining}
            <span className="sr-only"> characters left</span>
          </span>
          <Button type="submit" disabled={length === 0 || remaining < 0 || createTweet.isPending}>
            {replyingTo ? 'Reply' : 'Tweet'}
          </Button>
        </div>
      </div>
    </form>
  )
}
