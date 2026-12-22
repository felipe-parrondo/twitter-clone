import { type QueryClient, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '@/lib/api'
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
        // A request still on its way may have been answered before this tweet existed.
        await queryClient.cancelQueries({ queryKey })
        queryClient.setQueryData<Pages<Tweet>>(queryKey, (data) => data && prepend(data, tweet))
        void queryClient.invalidateQueries({ queryKey })
      }
    },
  })
}

export function useDeleteTweet() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (tweet: Tweet) => api(`/api/tweets/${tweet.id}`, { method: 'DELETE' }),
    onSuccess: (_, deleted) =>
      changeTweets(queryClient, (tweets) => tweets.filter((tweet) => tweet.id !== deleted.id)),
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
  })
}

/** Changes every loaded list, after stopping refreshes that would bring the old version back. */
async function changeTweets(queryClient: QueryClient, change: (tweets: Tweet[]) => Tweet[]) {
  await queryClient.cancelQueries({ queryKey: tweetsKey })
  queryClient.setQueriesData({ queryKey: tweetsKey }, changeItems(change))
}

function prepend(data: Pages<Tweet>, tweet: Tweet): Pages<Tweet> {
  const [first, ...rest] = data.pages
  return { ...data, pages: [{ ...first, items: [tweet, ...first.items] }, ...rest] }
}
