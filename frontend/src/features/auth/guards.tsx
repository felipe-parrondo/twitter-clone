import type { ReactNode } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router'
import { AccountContext, useSession } from '@/features/auth/session'
import { ErrorState, Spinner } from '@/components/states'

export function RequireSession() {
  const session = useSession()
  const location = useLocation()

  if (session.isPending) return <LoadingPage />
  if (session.isError) {
    return (
      <FullPage>
        <ErrorState error={session.error} onRetry={session.refetch} />
      </FullPage>
    )
  }
  if (!session.data) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return (
    <AccountContext value={session.data}>
      <Outlet />
    </AccountContext>
  )
}

/** Login and register. Someone with a session goes to the page they first asked for. */
export function RequireVisitor() {
  const session = useSession()
  const { state } = useLocation()

  if (session.isPending) return <LoadingPage />
  if (session.data)
    return <Navigate to={(state as { from?: string } | null)?.from ?? '/'} replace />
  return <Outlet />
}

function LoadingPage() {
  return (
    <FullPage>
      <Spinner label="Loading Chirp" />
    </FullPage>
  )
}

function FullPage({ children }: { children: ReactNode }) {
  return <main className="grid min-h-dvh place-items-center p-6">{children}</main>
}
