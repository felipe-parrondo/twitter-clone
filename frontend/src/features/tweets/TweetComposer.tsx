import { ImagePlus, X } from 'lucide-react'
import { type ChangeEvent, type SubmitEvent, useState } from 'react'
import { Avatar } from '@/components/Avatar'
import { Button } from '@/components/Button'
import { useAccount } from '@/features/auth/session'
import { useAttachedImage } from '@/features/tweets/attachedImage'
import { maxTweetLength, type Tweet, useCreateTweet } from '@/features/tweets/tweets'
import { fieldErrors } from '@/lib/api'
import { countCharacters } from '@/lib/text'

type TweetComposerProps = {
  /** Makes this a reply. */
  replyingTo?: Tweet
  autoFocus?: boolean
  onPosted?: () => void
}

export function TweetComposer({ replyingTo, autoFocus, onPosted }: TweetComposerProps) {
  const [content, setContent] = useState('')
  const { image, error: imageError, attach, remove } = useAttachedImage()
  const account = useAccount()
  const createTweet = useCreateTweet(replyingTo)

  const length = countCharacters(content.trim())
  const remaining = maxTweetLength - length
  const isEmpty = length === 0 && !image
  const prompt = replyingTo ? `Reply to @${replyingTo.author.username}` : 'What’s happening?'
  const error =
    imageError ?? fieldErrors(createTweet.error).image ?? createTweet.error?.message ?? null

  function submit(event: SubmitEvent) {
    event.preventDefault()
    createTweet.mutate(
      { content, image: image?.file },
      {
        onSuccess: () => {
          setContent('')
          remove()
          onPosted?.()
        },
      },
    )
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
        {image && <ImagePreview url={image.previewUrl} onRemove={remove} />}
        {error && (
          <p role="alert" className="text-sm font-medium text-danger">
            {error}
          </p>
        )}
        <div className="flex items-center gap-4">
          <ImagePicker onPick={attach} />
          <span
            aria-live={remaining <= 20 ? 'polite' : 'off'}
            className={`ml-auto text-sm tabular-nums ${remaining < 0 ? 'font-bold text-danger' : 'text-muted'}`}
          >
            {remaining}
            <span className="sr-only"> characters left</span>
          </span>
          <Button type="submit" disabled={isEmpty || remaining < 0 || createTweet.isPending}>
            {replyingTo ? 'Reply' : 'Tweet'}
          </Button>
        </div>
      </div>
    </form>
  )
}

function ImagePicker({ onPick }: { onPick: (file: File) => void }) {
  function pick(event: ChangeEvent<HTMLInputElement>) {
    const [file] = event.target.files ?? []
    if (file) onPick(file)
    event.target.value = '' // so that the same file can be picked again
  }

  return (
    <label className="-ml-2 grid size-10 cursor-pointer place-items-center rounded-full text-accent outline-offset-2 outline-accent hover:bg-canvas has-focus-visible:outline-2">
      <ImagePlus aria-hidden className="size-5.5" />
      <input
        type="file"
        accept="image/*"
        aria-label="Add an image"
        onChange={pick}
        className="sr-only"
      />
    </label>
  )
}

function ImagePreview({ url, onRemove }: { url: string; onRemove: () => void }) {
  return (
    <div className="relative w-fit">
      <img
        src={url}
        alt="Your attachment"
        className="max-h-72 max-w-full rounded-2xl border border-line"
      />
      <button
        type="button"
        aria-label="Remove image"
        onClick={onRemove}
        className="absolute top-2 right-2 grid size-10 place-items-center rounded-full bg-black/70 text-white hover:bg-black"
      >
        <X aria-hidden className="size-5" />
      </button>
    </div>
  )
}
