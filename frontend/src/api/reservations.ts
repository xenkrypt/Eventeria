import { request } from '@/api/client'
import type { ReservationDto } from '@/types/reservations'

export const reserveTickets = (eventId: string, quantity: number, idempotencyKey: string) =>
  request<ReservationDto>(`/api/events/${eventId}/reservations`, {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: { quantity },
  })

export const getReservation = (id: string) => request<ReservationDto>(`/api/reservations/${id}`)

export const releaseReservation = (id: string) =>
  request<void>(`/api/reservations/${id}`, { method: 'DELETE' })
