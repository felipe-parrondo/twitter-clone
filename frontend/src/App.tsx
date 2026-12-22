import { Navigate, Route, Routes } from 'react-router'
import { AppShell } from '@/components/AppShell'
import { RequireSession, RequireVisitor } from '@/features/auth/guards'
import { LoginPage } from '@/features/auth/LoginPage'
import { RegisterPage } from '@/features/auth/RegisterPage'
import { NotificationsPage } from '@/features/notifications/NotificationsPage'
import { ComposePage } from '@/features/tweets/ComposePage'
import { HomePage } from '@/features/tweets/HomePage'
import { ThreadPage } from '@/features/tweets/ThreadPage'
import { EditProfilePage } from '@/features/users/EditProfilePage'
import { FollowListPage } from '@/features/users/FollowListPage'
import { ProfilePage } from '@/features/users/ProfilePage'
import { SearchPage } from '@/features/users/SearchPage'

export function App() {
  return (
    <Routes>
      <Route element={<RequireVisitor />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>
      <Route element={<RequireSession />}>
        <Route element={<AppShell />}>
          <Route index element={<HomePage />} />
          <Route path="/compose" element={<ComposePage />} />
          <Route path="/search" element={<SearchPage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/t/:id" element={<ThreadPage />} />
          <Route path="/u/:username" element={<ProfilePage />} />
          <Route path="/u/:username/followers" element={<FollowListPage list="followers" />} />
          <Route path="/u/:username/following" element={<FollowListPage list="following" />} />
          <Route path="/settings/profile" element={<EditProfilePage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Route>
    </Routes>
  )
}
