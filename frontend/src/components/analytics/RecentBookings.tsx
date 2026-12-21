import { useState } from 'react'
import { BookingStatusBadge } from '@/components/bookings/BookingStatusBadge'
import { ErrorState } from '@/components/feedback/ErrorState'
import { Pagination } from '@/components/events/Pagination'
import { Skeleton } from '@/components/ui/skeleton'
import { useEventBookings } from '@/hooks/useAnalytics'
import { formatDateTime, formatPrice } from '@/lib/format'

const PAGE_SIZE = 10

export function RecentBookings({ eventId }: { eventId: string }) {
  const [page, setPage] = useState(1)
  const bookings = useEventBookings(eventId, page, PAGE_SIZE)

  return (
    <section aria-labelledby="bookings-heading" className="space-y-3">
      <h2 id="bookings-heading" className="font-semibold">
        Recent bookings
      </h2>

      {bookings.isPending && <Skeleton className="h-40 w-full rounded-2xl" aria-label="Loading bookings" />}
      {bookings.isError && <ErrorState message={bookings.error.message} onRetry={() => void bookings.refetch()} />}
      {bookings.data?.content.length === 0 && (
        <p className="rounded-2xl border border-dashed px-6 py-10 text-center text-sm text-muted-foreground">
          No bookings yet.
        </p>
      )}

      {bookings.data && bookings.data.content.length > 0 && (
        <>
          <div className="overflow-x-auto rounded-2xl border">
            <table className="w-full text-left text-sm">
              <thead className="border-b bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-2 font-medium">Reference</th>
                  <th className="px-4 py-2 font-medium">Attendee</th>
                  <th className="px-4 py-2 font-medium">Tickets</th>
                  <th className="px-4 py-2 font-medium">Total</th>
                  <th className="px-4 py-2 font-medium">Status</th>
                  <th className="px-4 py-2 font-medium">Booked</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {bookings.data.content.map((booking) => (
                  <tr key={booking.bookingReference}>
                    <td className="whitespace-nowrap px-4 py-3 font-mono text-xs">{booking.bookingReference}</td>
                    <td className="px-4 py-3">{booking.attendeeName}</td>
                    <td className="px-4 py-3">{booking.quantity}</td>
                    <td className="whitespace-nowrap px-4 py-3">{formatPrice(booking.totalCents)}</td>
                    <td className="px-4 py-3">
                      <BookingStatusBadge status={booking.status} />
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-muted-foreground">{formatDateTime(booking.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={page} totalPages={bookings.data.totalPages} onPageChange={setPage} />
        </>
      )}
    </section>
  )
}
