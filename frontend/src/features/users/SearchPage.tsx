import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { EmptyState, ErrorState, Spinner } from '@/components/states'
import { UserRow } from '@/features/users/UserRow'
import { useUserSearch } from '@/features/users/users'

const typingPause = 250

/**
 * The address holds the search, so results survive a reload and the back button. It changes as part
 * of typing, never on a timer, which could undo a link clicked in the meantime. Only requests wait.
 */
export function SearchPage() {
  const [params, setParams] = useSearchParams()
  const [text, setText] = useState(params.get('q') ?? '')
  const query = useSettled(text.trim(), typingPause)
  const results = useUserSearch(query)

  function search(value: string) {
    setText(value)
    setParams(value.trim() ? { q: value.trim() } : {}, { replace: true })
  }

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
          onChange={(e) => search(e.target.value)}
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

/** The latest value that has stayed the same for a while. */
function useSettled<T>(value: T, delay: number) {
  const [settled, setSettled] = useState(value)

  useEffect(() => {
    const timer = setTimeout(() => setSettled(value), delay)
    return () => clearTimeout(timer)
  }, [value, delay])

  return settled
}
