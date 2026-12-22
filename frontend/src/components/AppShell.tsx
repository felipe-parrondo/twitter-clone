import { Bell, House, LogOut, PenLine, Search, UserRound } from 'lucide-react'
import { Link, NavLink, Outlet, useLocation } from 'react-router'
import { Logo } from '@/components/Logo'
import { useAccount, useLogOut } from '@/features/auth/session'
import { useLiveUpdates } from '@/features/live/useLiveUpdates'
import { useUnreadCount } from '@/features/notifications/notifications'
import { SuggestionsColumn } from '@/features/users/SuggestionsColumn'

/**
 * Phone: top bar, content, bottom tabs. Tablet: a rail of icons beside the content.
 * Desktop: the rail grows labels, and suggestions appear on the right.
 */
export function AppShell() {
  const { username } = useAccount()
  const unread = useUnreadCount()
  useLiveUpdates()
  const logOut = useLogOut()
  const { pathname } = useLocation()
  const destinations = [
    { to: '/', label: 'Home', icon: House },
    { to: '/search', label: 'Search', icon: Search },
    { to: '/notifications', label: 'Notifications', icon: Bell, badge: unread },
    { to: `/u/${username}`, label: 'Profile', icon: UserRound },
  ]

  return (
    <div className="mx-auto flex min-h-dvh max-w-6xl flex-col sm:flex-row">
      <header className="flex items-center justify-between border-b border-line bg-surface px-4 py-2 sm:sticky sm:top-0 sm:h-dvh sm:flex-col sm:border-r sm:border-b-0 sm:px-3 sm:py-4 lg:w-60 lg:items-stretch lg:px-4">
        <div className="flex flex-col gap-6">
          <NavLink to="/" className="flex items-center gap-3 lg:px-3">
            <Logo />
            <span className="text-xl font-extrabold tracking-tight sm:sr-only lg:not-sr-only">
              Chirp
            </span>
          </NavLink>
          <nav
            aria-label="Main"
            className="fixed inset-x-0 bottom-0 z-20 flex justify-around border-t border-line bg-surface pb-[env(safe-area-inset-bottom)] sm:static sm:flex-col sm:gap-1 sm:border-0 sm:p-0"
          >
            {destinations.map(({ to, label, icon: Icon, badge = 0 }) => (
              <NavLink
                key={to}
                to={to}
                end={to === '/'}
                aria-label={badge > 0 ? `${label}, ${badge} new` : undefined}
                className="flex min-h-14 flex-1 items-center justify-center gap-4 font-semibold text-muted hover:text-ink aria-[current=page]:text-accent sm:min-h-12 sm:min-w-12 sm:flex-none sm:rounded-full sm:hover:bg-canvas lg:justify-start lg:px-3"
              >
                <span className="relative">
                  <Icon aria-hidden className="size-6" />
                  {badge > 0 && (
                    <span
                      aria-hidden
                      className="absolute -top-1.5 left-3.5 min-w-5 rounded-full bg-accent px-1 text-center text-xs leading-5 font-bold text-on-accent"
                    >
                      {badge > 99 ? '99+' : badge}
                    </span>
                  )}
                </span>
                <span className="sr-only lg:not-sr-only">{label}</span>
              </NavLink>
            ))}
          </nav>
        </div>
        <button
          type="button"
          onClick={() => logOut.mutate()}
          disabled={logOut.isPending}
          className="flex min-h-11 min-w-11 items-center justify-center gap-4 rounded-full font-semibold text-muted hover:bg-canvas hover:text-ink lg:justify-start lg:px-3"
        >
          <LogOut aria-hidden className="size-5" />
          <span className="sr-only lg:not-sr-only">Log out</span>
        </button>
      </header>
      <main className="min-w-0 flex-1 border-line bg-surface pb-20 sm:max-w-2xl sm:border-r sm:pb-0">
        <Outlet />
      </main>
      {pathname !== '/search' && <SuggestionsColumn />}
      {pathname === '/' && (
        <Link
          to="/compose"
          aria-label="Write a tweet"
          className="fixed right-4 bottom-[calc(4.5rem+env(safe-area-inset-bottom))] z-20 grid size-14 place-items-center rounded-full bg-accent text-on-accent shadow-lg sm:hidden"
        >
          <PenLine aria-hidden className="size-6" />
        </Link>
      )}
    </div>
  )
}
