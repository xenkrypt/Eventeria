import { useAuth } from '@/auth/useAuth'
import DiscoveryPage from '@/pages/DiscoveryPage'
import WelcomePage from '@/pages/WelcomePage'

export default function HomePage() {
  const { user } = useAuth()
  return user ? <DiscoveryPage /> : <WelcomePage />
}
