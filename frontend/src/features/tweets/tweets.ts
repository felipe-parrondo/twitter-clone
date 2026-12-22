import {
  type QueryClient,
  skipToken,
  useMutation,
  useQuery,
  useQueryClient,
} from '@tanstack/react-query'
import { api } from '@/lib/api'
import { changeCached } from '@/lib/cache'
import { changeItems, type Page, type Pages, useCursorList } from '@/lib/pages'

export type Tweet = {
  id: number
  content: string
  /** The size is known before the image has loaded, so nothing moves when it does. */
  image: { url: string; width: number; height: number } | null
  createdAt: string
  author: { username: string; displayName: string }
  /** The tweet this one answers, or null if it starts a conversation. */
  replyingTo: { id: number; username: string } | null
  likeCount: number
  likedByMe: boolean
  replyCount: number
}

/** A tweet and the conversation above it, starting with the first tweet. */
export type Thread = { ancestors: Tweet[]; tweet: Tweet }

export type NewTweet = { content: string; image?: Blob }

export const maxTweetLength = 280

/** Every list of tweets is cached under this key, so a change can reach all of them. */
const tweetsKey = ['tweets'] as const
export const homeKey = [...tweetsKey, 'home'] as const
const userKey = (username: string) => [...tweetsKey, 'user', username] as const
const repliesKey = (tweetId: number) => [...tweetsKey, 'replies', tweetId] as const
const threadsKey = ['threads'] as const
const announcedKey = ['announcedTweet'] as const

export function useTimeline() {
  return useCursorList<Tweet>(homeKey, '/api/timeline')
}

export function useUserTweets(username: string) {
  return useCursorList<Tweet>(userKey(username), `/api/users/${username}/tweets`)
}

export function useReplies(tweetId: number) {
  return useCursorList<Tweet>(repliesKey(tweetId), `/api/tweets/${tweetId}/replies`)
}

export function useThread(tweetId: number) {
  return useQuery({
    queryKey: [...threadsKey, tweetId],
    queryFn: () => api<Thread>(`/api/tweets/${tweetId}/thread`),
  })
}

/** Posts a tweet, or a reply if there is a tweet to answer. */
export function useCreateTweet(replyingTo?: Tweet) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ content, image }: NewTweet) => {
      const form = new FormData()
      form.set('content', content)
      if (replyingTo) form.set('replyToId', String(replyingTo.id))
      if (image) form.set('image', image, 'image.jpg')
      return api<Tweet>('/api/tweets', { method: 'POST', body: form })
    },
    onSuccess: async (tweet) => {
      if (replyingTo) await changeReplyCount(queryClient, replyingTo.id, 1)

      const list = replyingTo ? repliesKey(replyingTo.id) : homeKey
      for (const queryKey of [list, userKey(tweet.author.username)]) {
        await changeCached<Pages<Tweet>>(
          queryClient,
          queryKey,
          (data) => data && prepend(data, tweet),
        )
        void queryClient.invalidateQueries({ queryKey })
      }
    },
  })
}

/** Runs onDeleted even if the tweet's own card has left the screen by then. */
export function useDeleteTweet(onDeleted?: (tweet: Tweet) => void) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (tweet: Tweet) => api(`/api/tweets/${tweet.id}`, { method: 'DELETE' }),
    onSuccess: async (_, deleted) => {
      onDeleted?.(deleted)
      if (deleted.replyingTo) await changeReplyCount(queryClient, deleted.replyingTo.id, -1)
      const reload = await changeTweets(queryClient, (tweets) =>
        tweets.filter((tweet) => tweet.id !== deleted.id),
      )
      void reload()
    },
  })
}

/** Shows the change at once, and takes it back if the API refuses it. */
export function useSetLiked(tweetId: number) {
  const queryClient = useQueryClient()

  const show = (liked: boolean) =>
    changeTweets(queryClient, (tweets) =>
      tweets.map((tweet) =>
        tweet.id === tweetId && tweet.likedByMe !== liked
          ? { ...tweet, likedByMe: liked, likeCount: tweet.likeCount + (liked ? 1 : -1) }
          : tweet,
      ),
    )

  return useMutation({
    scope: { id: `like-${tweetId}` }, // quick taps reach the API one at a time, in order
    mutationFn: (liked: boolean) =>
      api(`/api/tweets/${tweetId}/like`, { method: liked ? 'PUT' : 'DELETE' }),
    onMutate: show,
    onError: (_, liked) => show(!liked),
    onSettled: (_data, _error, _liked, reload) => reload?.(),
  })
}

async function changeReplyCount(queryClient: QueryClient, tweetId: number, difference: number) {
  const reload = await changeTweets(queryClient, (tweets) =>
    tweets.map((tweet) =>
      tweet.id === tweetId ? { ...tweet, replyCount: tweet.replyCount + difference } : tweet,
    ),
  )
  void reload()
}

/** Changes tweets wherever they are on show. */
async function changeTweets(queryClient: QueryClient, change: (tweets: Tweet[]) => Tweet[]) {
  const reloadLists = await changeCached(queryClient, tweetsKey, changeItems(change))
  const reloadThreads = await changeCached<Thread>(
    queryClient,
    threadsKey,
    (thread) =>
      thread && {
        ancestors: change(thread.ancestors),
        tweet: change([thread.tweet])[0] ?? thread.tweet,
      },
  )
  return () => Promise.all([reloadLists(), reloadThreads()])
}

/** Remembers the newest tweet known to belong in the home timeline, loaded or not. */
export function announceTweet(queryClient: QueryClient, tweetId: number) {
  queryClient.setQueryData<number>(announcedKey, (newest = 0) => Math.max(newest, tweetId))
}

/** For after a time without live updates. If this fails, the next update makes up for it. */
export async function checkForNewTweets(queryClient: QueryClient) {
  const page = await api<Page<Tweet>>('/api/timeline').catch(() => null)
  if (page?.items.length) announceTweet(queryClient, page.items[0].id)
}

/**
 * Whether there are tweets that the home timeline does not show yet, and a way to show them. They
 * wait for a click, so that nothing moves while someone is reading.
 */
export function useNewTweets() {
  const queryClient = useQueryClient()
  const { data: announcedId = 0 } = useQuery<number>({
    queryKey: announcedKey,
    queryFn: skipToken,
    staleTime: Infinity,
  })
  const { data: timeline } = useTimeline()
  const newestShownId = timeline?.pages[0].items[0]?.id ?? 0

  const show = useMutation({
    mutationFn: () => {
      queryClient.setQueryData<Pages<Tweet>>(homeKey, onlyFirstPage)
      return queryClient.refetchQueries({ queryKey: homeKey }, { throwOnError: true })
    },
    // The announced tweet may have been deleted since, so don't rely on it being there now.
    onSuccess: () =>
      queryClient.setQueryData<number>(announcedKey, (id) => (id === announcedId ? 0 : id)),
  })

  return { available: Boolean(timeline) && announcedId > newestShownId, show }
}

/** The rest loads again on the way down, from where the new first page ends. */
function onlyFirstPage(data: Pages<Tweet> | undefined) {
  return data && { pages: data.pages.slice(0, 1), pageParams: data.pageParams.slice(0, 1) }
}

function prepend(data: Pages<Tweet>, tweet: Tweet): Pages<Tweet> {
  const [first, ...rest] = data.pages
  return { ...data, pages: [{ ...first, items: [tweet, ...first.items] }, ...rest] }
}
