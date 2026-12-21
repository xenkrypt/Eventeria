export type ReservationStatus = 'HELD' | 'CONFIRMED' | 'EXPIRED' | 'CANCELLED'

export interface ReservationDto {
  id: string
  eventId: string
  quantity: number
  status: ReservationStatus
  expiresAt: string
  totalCents: number
}
