import { Link, useLocation, useParams } from 'react-router'
import { ArrowLeft, CheckCircle2 } from 'lucide-react'
import { ApiError } from '@/api/client'
import { useAuth } from '@/auth/useAuth'
import { CancelBooking } from '@/components/bookings/CancelBooking'
import { TicketCard } from '@/components/bookings/TicketCard'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageLoader } from '@/components/feedback/LoadingState'
import { Button } from '@/components/ui/button'
import { useBooking } from '@/hooks/useBookings'

function arrivedFromCheckout(state: unknown): boolean {
  return typeof state === 'object' && state !== null && 'justBooked' in state && state.justBooked === true
}

export default function TicketPage() {
  const { bookingId = '' } = useParams()
  const { state } = useLocation()
  const { user } = useAuth()
  const booking = useBooking(bookingId)

  const back = (
    <Link to="/bookings" className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
      <ArrowLeft className="size-4" /> My tickets
    </Link>
  )

  if (booking.isPending) return <PageLoader label="Loading your ticket" />

  if (booking.isError) {
    const notFound = booking.error instanceof ApiError && booking.error.status === 404
    return (
      <div className="space-y-6">
        {back}
        {notFound ? (
          <EmptyState
            title="Ticket not found"
            description="This booking does not exist or belongs to another account."
            action={
              <Button asChild>
                <Link to="/bookings">Go to my tickets</Link>
              </Button>
            }
          />
        ) : (
          <ErrorState message={booking.error.message} onRetry={() => void booking.refetch()} />
        )}
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-md space-y-6">
      {back}
      {arrivedFromCheckout(state) && booking.data.status === 'CONFIRMED' && (
        <div
          role="status"
          className="flex items-start gap-3 rounded-xl bg-emerald-100 px-4 py-3 text-sm text-emerald-900 dark:bg-emerald-900/40 dark:text-emerald-100"
        >
          <CheckCircle2 className="mt-0.5 size-5 shrink-0" />
          <p>
            <span className="font-semibold">Booking confirmed!</span> Your tickets are ready below.
          </p>
        </div>
      )}
      <TicketCard booking={booking.data} attendeeName={user?.name ?? ''} />
      <CancelBooking booking={booking.data} />
    </div>
  )
}
