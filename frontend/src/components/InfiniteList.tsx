import type { InfiniteData, UseInfiniteQueryResult } from '@tanstack/react-query'
import { Fragment, type ReactNode, useEffect, useRef } from 'react'
import { Button } from '@/components/Button'
import { ErrorState, Spinner } from '@/components/states'
import type { Page } from '@/lib/pages'

type InfiniteListProps<T> = {
  query: UseInfiniteQueryResult<InfiniteData<Page<T>>>
  getKey: (item: T) => string | number
  renderItem: (item: T) => ReactNode
  empty: ReactNode
}

/** A list that loads its next page when its end comes near the screen. */
export function InfiniteList<T>({ query, getKey, renderItem, empty }: InfiniteListProps<T>) {
  if (query.isPending) return <Spinner label="Loading" />
  if (!query.data) return <ErrorState error={query.error!} onRetry={query.refetch} />

  const items = query.data.pages.flatMap((page) => page.items)
  if (items.length === 0 && !query.hasNextPage) return empty

  return (
    <>
      {items.map((item) => (
        <Fragment key={getKey(item)}>{renderItem(item)}</Fragment>
      ))}
      {query.hasNextPage ? (
        <LoadMore
          isLoading={query.isFetchingNextPage}
          failed={query.isFetchNextPageError}
          onLoad={query.fetchNextPage}
        />
      ) : (
        <p className="p-6 text-center text-sm text-muted">You’ve reached the end.</p>
      )}
    </>
  )
}

type LoadMoreProps = { isLoading: boolean; failed: boolean; onLoad: () => unknown }

/** Loads by itself when scrolled to. The button covers keyboards, and retries after a failure. */
function LoadMore({ isLoading, failed, onLoad }: LoadMoreProps) {
  const ref = useRef<HTMLDivElement>(null)
  const idle = !isLoading && !failed

  useEffect(() => {
    if (!idle) return
    const observer = new IntersectionObserver(([entry]) => entry.isIntersecting && onLoad(), {
      rootMargin: '600px',
    })
    observer.observe(ref.current!)
    return () => observer.disconnect()
  }, [idle, onLoad])

  return (
    <div ref={ref} className="grid place-items-center gap-3 p-6">
      {failed && <p className="text-muted">The next page didn’t load.</p>}
      <Button variant="outline" onClick={() => onLoad()} disabled={isLoading}>
        {isLoading ? 'Loading…' : 'Load more'}
      </Button>
    </div>
  )
}
