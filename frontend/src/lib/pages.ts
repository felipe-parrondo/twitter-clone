import { type QueryKey, useInfiniteQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export type Page<T> = { items: T[]; nextCursor: string | null }

/** Loads one of the API's cursor-paginated lists, a page at a time. */
export function useCursorList<T>(queryKey: QueryKey, path: string) {
  return useInfiniteQuery({
    queryKey,
    queryFn: ({ pageParam }) => api<Page<T>>(`${path}?cursor=${encodeURIComponent(pageParam)}`),
    initialPageParam: '',
    getNextPageParam: (page) => page.nextCursor,
  })
}
