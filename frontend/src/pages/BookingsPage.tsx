import { Link } from 'react-router'
import { BookingCard } from '@/components/bookings/BookingCard'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageLoader } from '@/components/feedback/LoadingState'
import { Button } from '@/components/ui/button'
import { useBookings } from '@/hooks/useBookings'

export default function BookingsPage() {
  const bookings = useBookings()

  if (bookings.isPending) return <PageLoader label="Loading your tickets" />
  if (bookings.isError) return <ErrorState message={bookings.error.message} onRetry={() => void bookings.refetch()} />

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold tracking-tight">My tickets</h1>
      {bookings.data.length === 0 ? (
        <EmptyState
          title="No tickets yet"
          description="When you book an event, your tickets will show up here."
          action={
            <Button asChild>
              <Link to="/events">Discover events</Link>
            </Button>
          }
        />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {bookings.data.map((booking) => (
            <BookingCard key={booking.id} booking={booking} />
          ))}
        </div>
      )}
    </div>
  )
}
