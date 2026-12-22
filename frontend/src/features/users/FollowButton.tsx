import { Button } from '@/components/Button'
import { type UserSummary, useSetFollowing } from '@/features/users/users'

type FollowButtonProps = { user: Pick<UserSummary, 'username' | 'followedByMe'> }

export function FollowButton({ user }: FollowButtonProps) {
  const setFollowing = useSetFollowing(user.username)

  return (
    <div className="flex shrink-0 flex-col items-end gap-1">
      <Button
        variant={user.followedByMe ? 'outline' : 'primary'}
        disabled={setFollowing.isPending}
        onClick={() => setFollowing.mutate(!user.followedByMe)}
      >
        {user.followedByMe ? 'Unfollow' : 'Follow'}{' '}
        <span className="sr-only">@{user.username}</span>
      </Button>
      {setFollowing.error && (
        <p role="alert" className="max-w-40 text-right text-sm text-danger">
          {setFollowing.error.message}
        </p>
      )}
    </div>
  )
}
