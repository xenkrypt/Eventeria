import { Link, useParams } from 'react-router'
import { ApiError } from '@/api/client'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageLoader } from '@/components/feedback/LoadingState'
import { CheckoutDetails } from '@/components/reservations/CheckoutDetails'
import { Button } from '@/components/ui/button'
import { useReservation } from '@/hooks/useReservations'

export default function CheckoutPage() {
  const { reservationId = '' } = useParams()
  const reservation = useReservation(reservationId)

  if (reservation.isPending) return <PageLoader label="Loading reservation" />

  if (reservation.isError) {
    if (reservation.error instanceof ApiError && reservation.error.status === 404) {
      return (
        <EmptyState
          title="Reservation not found"
          description="This reservation does not exist or belongs to another account."
          action={
            <Button asChild>
              <Link to="/">Browse events</Link>
            </Button>
          }
        />
      )
    }
    return <ErrorState message={reservation.error.message} onRetry={() => void reservation.refetch()} />
  }

  return (
    <div className="mx-auto max-w-md space-y-6">
      <h1 className="text-2xl font-bold tracking-tight">Your reservation</h1>
      <div className="rounded-2xl border p-6">
        <CheckoutDetails key={reservation.data.id} reservation={reservation.data} />
      </div>
    </div>
  )
}
