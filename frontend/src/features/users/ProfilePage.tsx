import { CalendarDays } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { Avatar } from '@/components/Avatar'
import { InfiniteList } from '@/components/InfiniteList'
import { PageHeader } from '@/components/PageHeader'
import { EmptyState, ErrorState, Spinner } from '@/components/states'
import { useAccount } from '@/features/auth/session'
import { TweetCard } from '@/features/tweets/TweetCard'
import { useUserTweets } from '@/features/tweets/tweets'
import { FollowButton } from '@/features/users/FollowButton'
import { type Profile, useProfile } from '@/features/users/users'
import { formatMonth } from '@/lib/time'

export function ProfilePage() {
  const username = useParams().username!.toLowerCase()
  const profile = useProfile(username)

  return (
    <>
      <PageHeader title={profile.data?.displayName ?? `@${username}`} />
      {profile.isPending && <Spinner label="Loading profile" />}
      {profile.isError && <ErrorState error={profile.error} onRetry={profile.refetch} />}
      {profile.data && (
        <>
          <ProfileSummary profile={profile.data} />
          <ProfileTweets username={username} />
        </>
      )}
    </>
  )
}

function ProfileSummary({ profile }: { profile: Profile }) {
  const isMe = useAccount().username === profile.username

  return (
    <section aria-label="Profile" className="flex flex-col gap-3 border-b border-line p-4">
      <div className="flex items-start justify-between gap-4">
        <Avatar {...profile} className="size-20 text-3xl" />
        {isMe ? (
          <Link
            to="/settings/profile"
            className="inline-flex min-h-10 items-center rounded-full border border-line px-5 font-semibold hover:bg-canvas"
          >
            Edit profile
          </Link>
        ) : (
          <FollowButton user={profile} />
        )}
      </div>
      <div>
        <h2 className="text-xl font-extrabold wrap-anywhere">{profile.displayName}</h2>
        <p className="text-muted">@{profile.username}</p>
      </div>
      {profile.bio && <p className="wrap-anywhere whitespace-pre-wrap">{profile.bio}</p>}
      <p className="flex items-center gap-1.5 text-sm text-muted">
        <CalendarDays aria-hidden className="size-4" /> Joined {formatMonth(profile.joinedAt)}
      </p>
      <p className="flex gap-5">
        <Link to={`/u/${profile.username}/following`} className="hover:underline">
          <b>{profile.followingCount}</b> <span className="text-muted">following</span>
        </Link>
        <Link to={`/u/${profile.username}/followers`} className="hover:underline">
          <b>{profile.followerCount}</b>{' '}
          <span className="text-muted">
            {profile.followerCount === 1 ? 'follower' : 'followers'}
          </span>
        </Link>
      </p>
    </section>
  )
}

function ProfileTweets({ username }: { username: string }) {
  return (
    <InfiniteList
      query={useUserTweets(username)}
      getKey={(tweet) => tweet.id}
      renderItem={(tweet) => <TweetCard tweet={tweet} />}
      empty={
        <EmptyState title="No tweets yet">When @{username} tweets, you’ll see it here.</EmptyState>
      }
    />
  )
}
