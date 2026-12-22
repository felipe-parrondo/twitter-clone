import { ArrowUp } from 'lucide-react'
import { useNewTweets } from '@/features/tweets/tweets'

/** Floats over the timeline, so that it can appear without moving anything. */
export function NewTweetsButton() {
  const { available, show } = useNewTweets()

  function click() {
    window.scrollTo({ top: 0 })
    show.mutate()
  }

  return (
    <div role="status" className="sticky top-20 z-10 flex h-0 items-center justify-center">
      {available && (
        <button
          type="button"
          onClick={click}
          disabled={show.isPending}
          className="flex h-10 shrink-0 items-center gap-2 rounded-full bg-accent px-4 font-semibold text-on-accent shadow-lg"
        >
          <ArrowUp aria-hidden className="size-4.5" />
          Show new tweets
        </button>
      )}
    </div>
  )
}
