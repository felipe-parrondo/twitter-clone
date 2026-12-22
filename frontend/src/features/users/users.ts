import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { Account } from '@/features/auth/session'
import { api } from '@/lib/api'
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

export type ProfileChanges = { displayName: string; bio: string }

const profileKey = (username: string) => ['profile', username] as const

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
