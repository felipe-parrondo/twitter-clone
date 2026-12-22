import { useNavigate } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { TweetComposer } from '@/features/tweets/TweetComposer'

/** Phones write on a page of their own, which leaves the timeline the whole screen. */
export function ComposePage() {
  const navigate = useNavigate()
  return (
    <>
      <PageHeader title="New tweet" />
      <TweetComposer autoFocus onPosted={() => navigate('/')} />
    </>
  )
}
