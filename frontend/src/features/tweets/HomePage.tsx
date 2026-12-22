import { Link } from 'react-router'
import { InfiniteList } from '@/components/InfiniteList'
import { PageHeader } from '@/components/PageHeader'
import { EmptyState } from '@/components/states'
import { NewTweetsButton } from '@/features/tweets/NewTweetsButton'
import { TweetCard } from '@/features/tweets/TweetCard'
import { TweetComposer } from '@/features/tweets/TweetComposer'
import { useTimeline } from '@/features/tweets/tweets'

export function HomePage() {
  return (
    <>
      <PageHeader title="Home" />
      <div className="hidden sm:block">
        <TweetComposer />
      </div>
      <NewTweetsButton />
      <InfiniteList
        query={useTimeline()}
        getKey={(tweet) => tweet.id}
        renderItem={(tweet) => <TweetCard tweet={tweet} />}
        empty={
          <EmptyState title="Your timeline is empty">
            Follow a few people and their tweets will show up here.{' '}
            <Link to="/search" className="font-semibold text-accent hover:underline">
              Find people
            </Link>
          </EmptyState>
        }
      />
    </>
  )
}
