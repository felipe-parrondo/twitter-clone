import { type InfiniteData, type QueryKey, useInfiniteQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'

export type Page<T> = { items: T[]; nextCursor: string | null }
export type Pages<T> = InfiniteData<Page<T>>

/** Loads one of the API's cursor-paginated lists, a page at a time. */
export function useCursorList<T>(queryKey: QueryKey, path: string) {
  return useInfiniteQuery({
    queryKey,
    queryFn: ({ pageParam }) => api<Page<T>>(`${path}?cursor=${encodeURIComponent(pageParam)}`),
    initialPageParam: '',
    getNextPageParam: (page) => page.nextCursor,
  })
}

/** Changes the items of a cached list. Does nothing if the list has not been loaded. */
export function changeItems<T>(change: (items: T[]) => T[]) {
  return (data: Pages<T> | undefined) =>
    data && {
      ...data,
      pages: data.pages.map((page) => ({ ...page, items: change(page.items) })),
    }
}
