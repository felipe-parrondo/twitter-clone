import { useState } from 'react'
import { Link } from 'react-router'
import { useAccount } from '@/features/auth/session'
import { UserRow } from '@/features/users/UserRow'
import { useUserSearch } from '@/features/users/users'

/** Desktop only. Offers a few people the user did not follow when the column first appeared. */
export function SuggestionsColumn() {
  const { username } = useAccount()
  const { data } = useUserSearch('')
  const [chosen, setChosen] = useState<string[]>()

  if (data && !chosen) {
    const strangers = data.filter((user) => !user.followedByMe && user.username !== username)
    setChosen(strangers.slice(0, 3).map((user) => user.username))
  }
  if (!data || !chosen?.length) return null

  return (
    <aside aria-label="People to follow" className="hidden w-80 shrink-0 p-4 lg:block">
      <div className="sticky top-4 overflow-hidden rounded-2xl border border-line bg-surface">
        <h2 className="border-b border-line p-4 text-lg font-bold">People to follow</h2>
        {data
          .filter((user) => chosen.includes(user.username))
          .map((user) => (
            <UserRow key={user.username} user={user} compact />
          ))}
        <Link to="/search" className="block p-4 font-semibold text-accent hover:bg-canvas">
          Find more people
        </Link>
      </div>
    </aside>
  )
}
