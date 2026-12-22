import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query'
import { ApiError } from '@/lib/api'

export const sessionKey = ['session'] as const

export function createQueryClient() {
  // A 401 from any request means the session ended, which sends the user to the login page.
  const onError = (error: Error) => {
    if (error instanceof ApiError && error.status === 401) client.setQueryData(sessionKey, null)
  }

  const client = new QueryClient({
    queryCache: new QueryCache({ onError }),
    mutationCache: new MutationCache({ onError }),
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        retry: (failures, error) => failures < 2 && isTemporary(error),
      },
    },
  })
  return client
}

function isTemporary(error: Error) {
  return !(error instanceof ApiError) || error.status === 0 || error.status >= 500
}
