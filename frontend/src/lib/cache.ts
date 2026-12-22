import type { QueryClient, QueryKey } from '@tanstack/react-query'

/**
 * Changes everything cached under a key. Requests already on their way may bring answers from before
 * the change, so they are stopped. Returns a function that sends them again, for when the API has the
 * change.
 */
export async function changeCached<T>(
  queryClient: QueryClient,
  queryKey: QueryKey,
  change: (data: T | undefined) => T | undefined,
) {
  const loading = queryClient.getQueryCache().findAll({ queryKey, fetchStatus: 'fetching' })
  const stopped = new Set(loading.map((query) => query.queryHash))

  await queryClient.cancelQueries({ queryKey })
  queryClient.setQueriesData({ queryKey }, change)

  return () =>
    queryClient.invalidateQueries({ queryKey, predicate: (query) => stopped.has(query.queryHash) })
}
