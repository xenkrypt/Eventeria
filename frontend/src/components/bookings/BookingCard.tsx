import { Link } from 'react-router'
import { BookingStatusBadge } from '@/components/bookings/BookingStatusBadge'
import { EventPoster } from '@/components/events/EventPoster'
import { formatDateTime } from '@/lib/format'
import type { BookingDto } from '@/types/bookings'

export function BookingCard({ booking }: { booking: BookingDto }) {
  const { event } = booking
  return (
    <Link
      to={`/tickets/${booking.id}`}
      className="flex gap-4 rounded-2xl border bg-card p-3 transition hover:-translate-y-0.5 hover:shadow-lg"
    >
      <EventPoster
        posterUrl={event.posterUrl}
        category="OTHER"
        title={event.title}
        className="size-20 shrink-0 rounded-xl sm:size-24"
      />
      <div className="min-w-0 flex-1 space-y-1">
        <div className="flex items-start justify-between gap-2">
          <h3 className="line-clamp-2 font-semibold leading-snug">{event.title}</h3>
          <BookingStatusBadge status={booking.status} />
        </div>
        <p className="text-sm text-muted-foreground">{formatDateTime(event.startsAt)}</p>
        <p className="text-sm text-muted-foreground">
          {booking.quantity} {booking.quantity === 1 ? 'ticket' : 'tickets'} · {booking.bookingReference}
        </p>
      </div>
    </Link>
  )
}
