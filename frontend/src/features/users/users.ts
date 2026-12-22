import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { Account } from '@/features/auth/session'
import { homeKey } from '@/features/tweets/tweets'
import { api } from '@/lib/api'
import { changeCached } from '@/lib/cache'
import { changeItems, useCursorList } from '@/lib/pages'
import { sessionKey } from '@/lib/queryClient'

export type Profile = {
  username: string
  displayName: string
  bio: string
  joinedAt: string
  followerCount: number
  followingCount: number
  followedByMe: boolean
}

/** A user as a row in a list. */
export type UserSummary = Pick<Profile, 'username' | 'displayName' | 'bio' | 'followedByMe'>

export type FollowList = 'followers' | 'following'
export type ProfileChanges = { displayName: string; bio: string }

const profileKey = (username: string) => ['profile', username] as const
const followListsKey = ['followLists'] as const
const searchKey = ['search'] as const

export function useProfile(username: string) {
  return useQuery({
    queryKey: profileKey(username),
    queryFn: () => api<Profile>(`/api/users/${username}`),
  })
}

export function useUpdateProfile() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: ProfileChanges) => api<Account>('/api/users/me', { method: 'PUT', body }),
    onSuccess: (account) => {
      queryClient.setQueryData(sessionKey, account)
      // The name appears on tweets and in lists too, so refetch everything but the session.
      void queryClient.invalidateQueries({ predicate: (q) => q.queryKey[0] !== sessionKey[0] })
    },
  })
}

export function useFollowList(username: string, list: FollowList) {
  return useCursorList<UserSummary>(
    [...followListsKey, list, username],
    `/api/users/${username}/${list}`,
  )
}

/** People whose name or username contains the text. A blank text lists everyone, up to a limit. */
export function useUserSearch(text: string) {
  return useQuery({
    queryKey: [...searchKey, text],
    queryFn: () => api<UserSummary[]>(`/api/users?query=${encodeURIComponent(text)}`),
    placeholderData: keepPreviousData,
  })
}

export function useSetFollowing(username: string) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (follow: boolean) =>
      api(`/api/users/${username}/follow`, { method: follow ? 'PUT' : 'DELETE' }),
    onSuccess: async (_, followedByMe) => {
      // Change rows where they stand, so that an unfollow can be undone from the same list.
      const change = (users: UserSummary[]) =>
        users.map((user) => (user.username === username ? { ...user, followedByMe } : user))
      const reloadLists = await changeCached(queryClient, followListsKey, changeItems(change))
      const reloadSearch = await changeCached<UserSummary[]>(
        queryClient,
        searchKey,
        (users) => users && change(users),
      )
      void reloadLists()
      void reloadSearch()
      void queryClient.invalidateQueries({ queryKey: followListsKey, refetchType: 'none' })

      await queryClient.cancelQueries({ queryKey: homeKey })
      void queryClient.invalidateQueries({ queryKey: homeKey })
      return queryClient.invalidateQueries({ queryKey: ['profile'] })
    },
  })
}
