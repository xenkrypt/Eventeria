export type BookingStatus = 'CONFIRMED' | 'CANCELLED'

export interface BookingEventSummary {
  id: string
  title: string
  startsAt: string
  location: string
  posterUrl: string | null
}

export interface BookingDto {
  id: string
  bookingReference: string
  status: BookingStatus
  quantity: number
  totalCents: number
  createdAt: string
  cancelledAt: string | null
  cancellable: boolean
  cancellableUntil: string
  event: BookingEventSummary
}
