import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { ApiError } from '@/api/client'
import { useAuth } from '@/auth/useAuth'
import { AvailabilityNotice } from '@/components/reservations/AvailabilityNotice'
import { QuantityStepper } from '@/components/reservations/QuantityStepper'
import { Button } from '@/components/ui/button'
import { useReserveTickets } from '@/hooks/useReservations'
import { availabilityLevel, MAX_TICKETS_PER_RESERVATION } from '@/lib/availability'
import { formatPrice } from '@/lib/format'
import type { EventDto } from '@/types/events'

export function ReservePanel({ event }: { event: EventDto }) {
  const { user, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const reserve = useReserveTickets(event.id)
  const [selected, setSelected] = useState(1)

  const available = event.availableTickets ?? 0
  const max = Math.min(MAX_TICKETS_PER_RESERVATION, available)
  const quantity = Math.max(1, Math.min(selected, max))

  const submit = () => {
    reserve.mutate(quantity, {
      onSuccess: (reservation) => void navigate(`/checkout/${reservation.id}`),
      onError: (error) => {
        if (error instanceof ApiError && error.status === 401) {
          logout()
          void navigate('/login', { state: { from: location } })
        }
      },
    })
  }

  const changeQuantity = (value: number) => {
    reserve.reset()
    setSelected(value)
  }

  if (availabilityLevel(available) === 'sold-out') {
    return (
      <div className="space-y-3 border-t pt-4">
        <AvailabilityNotice available={available} />
        <Button className="w-full" disabled>
          Reserve tickets
        </Button>
      </div>
    )
  }

  return (
    <div className="space-y-4 border-t pt-4">
      <AvailabilityNotice available={available} />
      {!user && (
        <Button className="w-full" asChild>
          <Link to="/login" state={{ from: location }}>
            Log in to reserve
          </Link>
        </Button>
      )}
      {user?.role === 'ORGANIZER' && (
        <p className="rounded-lg bg-muted px-3 py-2 text-sm text-muted-foreground">
          Organizers cannot book tickets. Use an attendee account to reserve.
        </p>
      )}
      {user?.role === 'ATTENDEE' && (
        <>
          <div className="flex items-center justify-between gap-4">
            <QuantityStepper
              value={quantity}
              min={1}
              max={max}
              disabled={reserve.isPending}
              onChange={changeQuantity}
            />
            <div className="text-right">
              <p className="text-xs text-muted-foreground">Total</p>
              <p className="text-lg font-semibold">{formatPrice(event.priceCents * quantity)}</p>
            </div>
          </div>
          {reserve.isError && (
            <p role="alert" className="text-sm text-destructive">
              {reserve.error.message}
            </p>
          )}
          <Button className="w-full" disabled={reserve.isPending} onClick={submit}>
            {reserve.isPending ? 'Reserving…' : 'Reserve tickets'}
          </Button>
        </>
      )}
    </div>
  )
}
