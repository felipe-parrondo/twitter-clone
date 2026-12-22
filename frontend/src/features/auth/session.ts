import { type QueryClient, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { createContext, useContext } from 'react'
import { api, ApiError } from '@/lib/api'
import { sessionKey } from '@/lib/queryClient'

export type Account = {
  email: string
  username: string
  displayName: string
  bio: string
}

export type Credentials = { email: string; password: string }
export type Registration = Credentials & { username: string; displayName: string }

/** The logged-in account, or null for a visitor. */
export function useSession() {
  return useQuery({ queryKey: sessionKey, queryFn: fetchSession, staleTime: Infinity })
}

/**
 * Set by the route guard. Reading the session query directly would briefly give components null
 * while someone logs out, before the guard has replaced the page.
 */
export const AccountContext = createContext<Account | null>(null)

/** The logged-in account, for components inside a protected route. */
export function useAccount() {
  const account = useContext(AccountContext)
  if (!account) throw new Error('useAccount needs a protected route around it')
  return account
}

export function useLogIn() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: Credentials) => api<Account>('/api/auth/login', { method: 'POST', body }),
    onSuccess: (account) => changeSession(queryClient, account),
  })
}

export function useRegister() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: Registration) =>
      api<Account>('/api/auth/register', { method: 'POST', body }),
    onSuccess: (account) => changeSession(queryClient, account),
  })
}

export function useLogOut() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => api('/api/auth/logout', { method: 'POST' }),
    onSuccess: () => changeSession(queryClient, null),
  })
}

async function fetchSession() {
  try {
    return await api<Account>('/api/auth/me')
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) return null
    throw error
  }
}

/** Everything cached was fetched for the previous user, so none of it may outlive them. */
function changeSession(queryClient: QueryClient, account: Account | null) {
  queryClient.setQueryData(sessionKey, account)
  queryClient.removeQueries({ predicate: ({ queryKey }) => queryKey[0] !== sessionKey[0] })
}
