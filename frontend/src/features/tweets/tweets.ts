import { type QueryClient, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '@/lib/api'
import { changeCached } from '@/lib/cache'
import { changeItems, type Pages, useCursorList } from '@/lib/pages'

export type Tweet = {
  id: number
  content: string
  createdAt: string
  author: { username: string; displayName: string }
  likeCount: number
  likedByMe: boolean
}

export const maxTweetLength = 280

/** Every list of tweets is cached under this key, so a change can reach all of them. */
const tweetsKey = ['tweets'] as const
export const homeKey = [...tweetsKey, 'home'] as const
const userKey = (username: string) => [...tweetsKey, 'user', username] as const

export function useTimeline() {
  return useCursorList<Tweet>(homeKey, '/api/timeline')
}

export function useUserTweets(username: string) {
  return useCursorList<Tweet>(userKey(username), `/api/users/${username}/tweets`)
}

export function useCreateTweet() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (content: string) =>
      api<Tweet>('/api/tweets', { method: 'POST', body: { content } }),
    onSuccess: async (tweet) => {
      for (const queryKey of [homeKey, userKey(tweet.author.username)]) {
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

export function useDeleteTweet() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (tweet: Tweet) => api(`/api/tweets/${tweet.id}`, { method: 'DELETE' }),
    onSuccess: async (_, deleted) => {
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

/** Changes tweets wherever they are on show. */
function changeTweets(queryClient: QueryClient, change: (tweets: Tweet[]) => Tweet[]) {
  return changeCached(queryClient, tweetsKey, changeItems(change))
}

function prepend(data: Pages<Tweet>, tweet: Tweet): Pages<Tweet> {
  const [first, ...rest] = data.pages
  return { ...data, pages: [{ ...first, items: [tweet, ...first.items] }, ...rest] }
}
