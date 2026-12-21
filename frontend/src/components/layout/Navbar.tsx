import { useState } from 'react'
import { Link, NavLink } from 'react-router'
import { Menu, X } from 'lucide-react'
import { useAuth } from '@/auth/useAuth'
import banner from '@/assets/eventeria-banner.png'
import { NotificationBell } from '@/components/notifications/NotificationBell'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import { ThemeToggle } from '@/theme/ThemeToggle'

const linkClass = ({ isActive }: { isActive: boolean }) =>
  cn(
    'relative rounded-md px-3 py-2 text-base font-semibold tracking-wide transition-colors hover:text-brand',
    'after:absolute after:inset-x-3 after:bottom-1 after:h-0.5 after:origin-left after:scale-x-0 after:rounded-full after:bg-brand after:transition-transform after:duration-300 hover:after:scale-x-100',
    isActive && 'text-brand after:scale-x-100',
  )

export function Navbar() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)
  const close = () => setOpen(false)

  return (
    <header className="glass sticky top-0 z-30 border-x-0 border-t-0">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
        <Link
          to="/"
          onClick={close}
          aria-label="Eventeria home"
          className="group -ml-1 rounded-xl py-1 pl-1 pr-3 transition-colors dark:bg-[oklch(0.93_0.035_85)]"
        >
          <img
            src={banner}
            alt="Eventeria"
            className="h-11 w-auto transition-transform duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] group-hover:-rotate-2 group-hover:scale-105 group-active:scale-95"
          />
        </Link>

        <div className="flex items-center gap-1 md:hidden">
          {user && <NotificationBell />}
          <ThemeToggle />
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
            'glass absolute inset-x-0 top-16 flex-col gap-1 border-x-0 border-t-0 p-4 md:static md:flex md:flex-row md:items-center md:gap-2 md:border-0 md:bg-transparent md:p-0 md:backdrop-filter-none',
            open ? 'animate-page-in flex' : 'hidden',
          )}
        >
          <NavLink to="/events" end className={linkClass} onClick={close}>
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
            <ThemeToggle className="max-md:hidden" />
            {user ? (
              <>
                <NotificationBell className="max-md:hidden" />
                <span className="px-1 text-muted-foreground">{user.name}</span>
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
