import { CalendarDays, MapPin } from 'lucide-react'
import { BookingStatusBadge } from '@/components/bookings/BookingStatusBadge'
import { TicketQrCode } from '@/components/bookings/TicketQrCode'
import { EventPoster } from '@/components/events/EventPoster'
import { formatDateTime, formatPrice } from '@/lib/format'
import type { BookingDto } from '@/types/bookings'

interface TicketCardProps {
  booking: BookingDto
  attendeeName: string
}

function Field({ label, value }: { label: string; value: string | number }) {
  return (
    <div>
      <dt className="text-xs uppercase tracking-wide text-muted-foreground">{label}</dt>
      <dd className="font-medium">{value}</dd>
    </div>
  )
}

export function TicketCard({ booking, attendeeName }: TicketCardProps) {
  const { event } = booking
  const cancelled = booking.status === 'CANCELLED'

  return (
    <article className="overflow-hidden rounded-2xl border bg-card shadow-sm">
      <EventPoster
        posterUrl={event.posterUrl}
        category="OTHER"
        title={event.title}
        className={`aspect-[16/7] w-full ${cancelled ? 'grayscale' : ''}`}
      />
      <div className="space-y-5 p-6">
        <div className="flex items-start justify-between gap-3">
          <h1 className="text-xl font-bold leading-snug">{event.title}</h1>
          <BookingStatusBadge status={booking.status} />
        </div>
        <div className="space-y-1 text-sm text-muted-foreground">
          <p className="flex items-center gap-2">
            <CalendarDays className="size-4 shrink-0" />
            {formatDateTime(event.startsAt)}
          </p>
          <p className="flex items-center gap-2">
            <MapPin className="size-4 shrink-0" />
            {event.location}
          </p>
        </div>
        <dl className="grid grid-cols-2 gap-4 border-t border-dashed pt-5 text-sm">
          <Field label="Attendee" value={attendeeName} />
          <Field label="Tickets" value={booking.quantity} />
          <Field label="Total" value={formatPrice(booking.totalCents)} />
          <Field label="Booking reference" value={booking.bookingReference} />
        </dl>
        {cancelled ? (
          <div role="status" className="rounded-xl bg-muted px-4 py-5 text-center text-sm text-muted-foreground">
            This booking was cancelled
            {booking.cancelledAt ? ` on ${formatDateTime(booking.cancelledAt)}` : ''}. The ticket is no longer valid.
          </div>
        ) : (
          <div className="flex flex-col items-center gap-2 border-t border-dashed pt-5">
            <TicketQrCode reference={booking.bookingReference} />
            <p className="text-xs text-muted-foreground">Show this code at the entrance</p>
          </div>
        )}
      </div>
    </article>
  )
}
