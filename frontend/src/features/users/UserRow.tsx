import { Link } from 'react-router'
import { Avatar } from '@/components/Avatar'
import { useAccount } from '@/features/auth/session'
import { FollowButton } from '@/features/users/FollowButton'
import type { UserSummary } from '@/features/users/users'

/** Compact rows leave out the bio, for narrow columns. */
export function UserRow({ user, compact }: { user: UserSummary; compact?: boolean }) {
  const isMe = useAccount().username === user.username

  return (
    <div
      className={`flex gap-3 border-b border-line ${compact ? 'items-center p-3 text-sm' : 'items-start p-4'}`}
    >
      <Link to={`/u/${user.username}`} className="group flex min-w-0 flex-1 gap-3">
        <Avatar {...user} className={compact ? 'size-10 text-sm' : undefined} />
        <span className="min-w-0">
          <span className="block truncate font-bold group-hover:underline">{user.displayName}</span>
          <span className="block truncate text-muted">@{user.username}</span>
          {user.bio && !compact && (
            <span className="mt-1 line-clamp-2 wrap-anywhere">{user.bio}</span>
          )}
        </span>
      </Link>
      {!isMe && <FollowButton user={user} />}
    </div>
  )
}
