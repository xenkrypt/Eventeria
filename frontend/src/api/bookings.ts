import { request } from '@/api/client'
import type { BookingDto } from '@/types/bookings'

export const listBookings = () => request<BookingDto[]>('/api/bookings')

export const getBooking = (id: string) => request<BookingDto>(`/api/bookings/${id}`)

export const cancelBooking = (id: string) => request<BookingDto>(`/api/bookings/${id}/cancel`, { method: 'POST' })
