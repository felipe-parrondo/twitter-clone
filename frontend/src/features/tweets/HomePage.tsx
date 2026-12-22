import { PageHeader } from '@/components/PageHeader'
import { EmptyState } from '@/components/states'
import { TweetComposer } from '@/features/tweets/TweetComposer'

export function HomePage() {
  return (
    <>
      <PageHeader title="Home" />
      <TweetComposer />
      <EmptyState title="Nothing here yet">
        Tweets from people you follow will show up here.
      </EmptyState>
    </>
  )
}
