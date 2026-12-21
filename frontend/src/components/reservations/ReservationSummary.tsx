import { Link } from 'react-router'
import { formatDateTime, formatPrice } from '@/lib/format'
import type { EventDto } from '@/types/events'
import type { ReservationDto } from '@/types/reservations'

interface ReservationSummaryProps {
  reservation: ReservationDto
  event: EventDto
}

export function ReservationSummary({ reservation, event }: ReservationSummaryProps) {
  return (
    <dl className="space-y-3 text-sm">
      <div className="flex justify-between gap-4">
        <dt className="text-muted-foreground">Event</dt>
        <dd className="text-right font-medium">
          <Link to={`/events/${event.id}`} className="hover:underline">
            {event.title}
          </Link>
        </dd>
      </div>
      <div className="flex justify-between gap-4">
        <dt className="text-muted-foreground">Date and time</dt>
        <dd className="text-right font-medium">{formatDateTime(event.startsAt)}</dd>
      </div>
      <div className="flex justify-between gap-4">
        <dt className="text-muted-foreground">Tickets</dt>
        <dd className="font-medium">{reservation.quantity}</dd>
      </div>
      <div className="flex justify-between gap-4 border-t pt-3 text-base">
        <dt className="font-medium">Total</dt>
        <dd className="font-semibold">{formatPrice(reservation.totalCents)}</dd>
      </div>
    </dl>
  )
}
