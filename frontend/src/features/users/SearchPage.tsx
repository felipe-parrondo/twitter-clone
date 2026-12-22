import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { EmptyState, ErrorState, Spinner } from '@/components/states'
import { UserRow } from '@/features/users/UserRow'
import { useUserSearch } from '@/features/users/users'

const typingPause = 250

/** The address holds the search, so results survive a reload and the back button. */
export function SearchPage() {
  const [params, setParams] = useSearchParams()
  const query = params.get('q') ?? ''
  const [text, setText] = useState(query)
  const results = useUserSearch(query)

  useEffect(() => {
    if (text.trim() === query) return
    const timer = setTimeout(
      () => setParams(text.trim() ? { q: text.trim() } : {}, { replace: true }),
      typingPause,
    )
    return () => clearTimeout(timer)
  }, [text, query, setParams])

  return (
    <>
      <PageHeader title="Search" />
      <div className="border-b border-line p-4">
        <input
          type="search"
          aria-label="Search people"
          placeholder="Name or username"
          autoCapitalize="none"
          spellCheck={false}
          value={text}
          onChange={(e) => setText(e.target.value)}
          className="min-h-11 w-full rounded-full border border-line bg-canvas px-5 text-base placeholder:text-muted"
        />
      </div>
      {results.isPending && <Spinner label="Searching" />}
      {results.isError && <ErrorState error={results.error} onRetry={results.refetch} />}
      {results.data?.map((user) => (
        <UserRow key={user.username} user={user} />
      ))}
      {results.data?.length === 0 && (
        <EmptyState title="Nobody found">
          No name or username contains “{query}”. Check the spelling or try fewer letters.
        </EmptyState>
      )}
    </>
  )
}
