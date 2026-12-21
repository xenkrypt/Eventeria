import { Link } from 'react-router'
import { CalendarDays, MapPin } from 'lucide-react'
import { EventPoster } from '@/components/events/EventPoster'
import { formatDateTime, formatPrice } from '@/lib/format'
import type { EventDto } from '@/types/events'
import type { ReservationDto } from '@/types/reservations'

interface ReservationSummaryProps {
  reservation: ReservationDto
  event: EventDto
}

export function ReservationSummary({ reservation, event }: ReservationSummaryProps) {
  return (
    <div className="space-y-5">
      <div className="flex gap-4">
        <EventPoster
          posterUrl={event.posterUrl}
          category={event.category}
          title={event.title}
          className="size-20 shrink-0 rounded-xl"
        />
        <div className="min-w-0 space-y-1">
          <Link to={`/events/${event.id}`} className="line-clamp-2 font-semibold leading-snug hover:underline">
            {event.title}
          </Link>
          <p className="flex items-center gap-1.5 text-sm text-muted-foreground">
            <CalendarDays className="size-3.5 shrink-0" />
            {formatDateTime(event.startsAt)}
          </p>
          <p className="flex items-center gap-1.5 text-sm text-muted-foreground">
            <MapPin className="size-3.5 shrink-0" />
            <span className="truncate">{event.location}</span>
          </p>
        </div>
      </div>
      <dl className="space-y-3 text-sm">
        <div className="flex justify-between gap-4">
          <dt className="text-muted-foreground">Price per ticket</dt>
          <dd className="font-medium">{formatPrice(event.priceCents)}</dd>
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
    </div>
  )
}
