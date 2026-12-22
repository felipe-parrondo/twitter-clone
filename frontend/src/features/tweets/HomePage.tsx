import { PageHeader } from '@/components/PageHeader'
import { EmptyState } from '@/components/states'

export function HomePage() {
  return (
    <>
      <PageHeader title="Home" />
      <EmptyState title="Nothing here yet">
        Tweets from people you follow will show up here.
      </EmptyState>
    </>
  )
}
