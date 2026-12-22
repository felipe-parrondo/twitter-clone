import { NavLink, useParams } from 'react-router'
import { InfiniteList } from '@/components/InfiniteList'
import { PageHeader } from '@/components/PageHeader'
import { EmptyState } from '@/components/states'
import { UserRow } from '@/features/users/UserRow'
import { type FollowList, useFollowList } from '@/features/users/users'

const lists = { followers: 'Followers', following: 'Following' }

export function FollowListPage({ list }: { list: FollowList }) {
  const username = useParams().username!.toLowerCase()

  return (
    <>
      <PageHeader title={`@${username}`} />
      <nav aria-label="Follow lists" className="flex border-b border-line">
        {Object.entries(lists).map(([path, label]) => (
          <NavLink
            key={path}
            to={`/u/${username}/${path}`}
            replace
            className="flex-1 border-b-3 border-transparent p-3 text-center font-semibold text-muted hover:bg-canvas aria-[current=page]:border-accent aria-[current=page]:text-ink"
          >
            {label}
          </NavLink>
        ))}
      </nav>
      <InfiniteList
        query={useFollowList(username, list)}
        getKey={(user) => user.username}
        renderItem={(user) => <UserRow user={user} />}
        empty={
          list === 'followers' ? (
            <EmptyState title="No followers yet">
              People who follow @{username} will show up here.
            </EmptyState>
          ) : (
            <EmptyState title="Not following anyone yet">
              People @{username} follows will show up here.
            </EmptyState>
          )
        }
      />
    </>
  )
}
