import { Outlet, useLocation } from 'react-router'
import ClickSpark from '@/components/bits/ClickSpark'
import { Navbar } from '@/components/layout/Navbar'

export function AppLayout() {
  const { pathname } = useLocation()

  return (
    <ClickSpark sparkColor="#d9822b" sparkCount={9} sparkRadius={22} sparkSize={9} duration={550} shape="streak">
      <div className="flex min-h-svh flex-col">
        <Navbar />
        <main key={pathname} className="animate-page-in mx-auto w-full max-w-6xl flex-1 px-4 py-8">
          <Outlet />
        </main>
      </div>
    </ClickSpark>
  )
}
