import { Link, useNavigate } from 'react-router'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageLoader } from '@/components/feedback/LoadingState'
import { HoldCountdown } from '@/components/reservations/HoldCountdown'
import { ReservationSummary } from '@/components/reservations/ReservationSummary'
import { Button } from '@/components/ui/button'
import { useEvent } from '@/hooks/useEvents'
import { useCountdown } from '@/hooks/useCountdown'
import { useReleaseReservation } from '@/hooks/useReservations'
import type { ReservationDto } from '@/types/reservations'

const ENDED_MESSAGES = {
  EXPIRED: 'Your hold has expired and the tickets went back on sale.',
  CANCELLED: 'You released these tickets.',
  CONFIRMED: 'This reservation is already confirmed.',
  HELD: 'Your hold has expired and the tickets went back on sale.',
} as const

export function CheckoutDetails({ reservation }: { reservation: ReservationDto }) {
  const navigate = useNavigate()
  const event = useEvent(reservation.eventId)
  const release = useReleaseReservation()
  const remainingMs = useCountdown(reservation.expiresAt)

  if (event.isPending) return <PageLoader label="Loading reservation" />
  if (event.isError) return <ErrorState message={event.error.message} onRetry={() => void event.refetch()} />

  const isActive = reservation.status === 'HELD' && remainingMs > 0

  return (
    <div className="space-y-6">
      <ReservationSummary reservation={reservation} event={event.data} />
      {isActive ? (
        <>
          <HoldCountdown remainingMs={remainingMs} />
          {release.isError && (
            <p role="alert" className="text-sm text-destructive">
              {release.error.message}
            </p>
          )}
          <Button
            variant="outline"
            className="w-full"
            disabled={release.isPending}
            onClick={() =>
              release.mutate(reservation.id, { onSuccess: () => void navigate(`/events/${reservation.eventId}`) })
            }
          >
            {release.isPending ? 'Releasing…' : 'Release tickets'}
          </Button>
        </>
      ) : (
        <div role="status" className="space-y-4 rounded-xl bg-muted px-4 py-5 text-center">
          <p className="text-sm text-muted-foreground">{ENDED_MESSAGES[reservation.status]}</p>
          <Button asChild>
            <Link to={`/events/${reservation.eventId}`}>Back to the event</Link>
          </Button>
        </div>
      )}
    </div>
  )
}
