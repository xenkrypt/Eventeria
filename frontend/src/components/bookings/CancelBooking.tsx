import { useState } from 'react'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { useCancelBooking } from '@/hooks/useBookings'
import { formatDateTime } from '@/lib/format'
import type { BookingDto } from '@/types/bookings'

export function CancelBooking({ booking }: { booking: BookingDto }) {
  const [open, setOpen] = useState(false)
  const cancel = useCancelBooking()

  if (booking.status === 'CANCELLED') return null

  if (!booking.cancellable) {
    return (
      <p className="text-center text-sm text-muted-foreground">
        This booking can no longer be cancelled. Cancelling was allowed until {formatDateTime(booking.cancellableUntil)}.
      </p>
    )
  }

  return (
    <>
      <Button variant="outline" className="w-full" onClick={() => setOpen(true)}>
        Cancel booking
      </Button>
      <Dialog open={open} onOpenChange={(next) => !cancel.isPending && setOpen(next)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Cancel this booking?</DialogTitle>
            <DialogDescription>
              {booking.quantity === 1
                ? 'Your ticket is released straight away and goes back on sale.'
                : `Your ${booking.quantity} tickets are released straight away and go back on sale.`} This cannot be undone. You can cancel until {formatDateTime(booking.cancellableUntil)}.
            </DialogDescription>
          </DialogHeader>
          {cancel.isError && (
            <p role="alert" className="text-sm text-destructive">
              {cancel.error.message}
            </p>
          )}
          <DialogFooter>
            <Button variant="outline" disabled={cancel.isPending} onClick={() => setOpen(false)}>
              Keep booking
            </Button>
            <Button
              variant="destructive"
              disabled={cancel.isPending}
              onClick={() => cancel.mutate(booking.id, { onSuccess: () => setOpen(false) })}
            >
              {cancel.isPending ? 'Cancelling…' : 'Yes, cancel booking'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  )
}
