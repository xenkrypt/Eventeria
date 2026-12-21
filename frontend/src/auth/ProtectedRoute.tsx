import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '@/auth/useAuth'
import { PageLoader } from '@/components/feedback/LoadingState'
import type { Role } from '@/types/auth'

export function ProtectedRoute({ role }: { role?: Role }) {
  const { user, isLoading } = useAuth()
  const location = useLocation()

  if (isLoading) return <PageLoader label="Checking your session" />
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />
  if (role && user.role !== role) return <Navigate to="/not-allowed" replace />
  return <Outlet />
}
