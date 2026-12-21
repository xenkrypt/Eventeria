import { useState } from 'react'
import { Link, NavLink } from 'react-router'
import { Menu, Ticket, X } from 'lucide-react'
import { useAuth } from '@/auth/useAuth'
import { NotificationBell } from '@/components/notifications/NotificationBell'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

const linkClass = ({ isActive }: { isActive: boolean }) =>
  cn('rounded-md px-3 py-2 text-sm font-medium transition-colors hover:bg-muted', isActive && 'bg-muted')

export function Navbar() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)
  const close = () => setOpen(false)

  return (
    <header className="sticky top-0 z-30 border-b bg-background/80 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
        <Link to="/" onClick={close} className="flex items-center gap-2 text-lg font-bold tracking-tight">
          <span className="flex size-8 items-center justify-center rounded-lg bg-gradient-to-br from-violet-600 to-indigo-600 text-white">
            <Ticket className="size-4" />
          </span>
          Eventeria
        </Link>

        <div className="flex items-center gap-1 md:hidden">
          {user && <NotificationBell />}
          <Button
            variant="ghost"
            size="icon"
            aria-label={open ? 'Close menu' : 'Open menu'}
            aria-expanded={open}
            onClick={() => setOpen((value) => !value)}
          >
            {open ? <X /> : <Menu />}
          </Button>
        </div>

        <nav
          className={cn(
            'absolute inset-x-0 top-16 flex-col gap-1 border-b bg-background p-4 md:static md:flex md:flex-row md:items-center md:gap-2 md:border-0 md:bg-transparent md:p-0',
            open ? 'flex' : 'hidden',
          )}
        >
          <NavLink to="/" end className={linkClass} onClick={close}>
            Events
          </NavLink>
          {user?.role === 'ATTENDEE' && (
            <NavLink to="/bookings" className={linkClass} onClick={close}>
              My tickets
            </NavLink>
          )}
          {user?.role === 'ORGANIZER' && (
            <>
              <NavLink to="/organizer/dashboard" className={linkClass} onClick={close}>
                Dashboard
              </NavLink>
              <NavLink to="/organizer/events" end className={linkClass} onClick={close}>
                My events
              </NavLink>
              <NavLink to="/organizer/events/new" className={linkClass} onClick={close}>
                Create event
              </NavLink>
            </>
          )}
          <div className="mt-2 flex items-center gap-2 md:ml-4 md:mt-0">
            {user ? (
              <>
                <NotificationBell className="max-md:hidden" />
                <span className="px-1 text-sm text-muted-foreground">{user.name}</span>
                <Button
                  variant="outline"
                  onClick={() => {
                    close()
                    logout()
                  }}
                >
                  Log out
                </Button>
              </>
            ) : (
              <>
                <Button variant="ghost" asChild>
                  <Link to="/login" onClick={close}>
                    Log in
                  </Link>
                </Button>
                <Button asChild>
                  <Link to="/signup" onClick={close}>
                    Sign up
                  </Link>
                </Button>
              </>
            )}
          </div>
        </nav>
      </div>
    </header>
  )
}
