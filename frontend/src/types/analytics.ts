import type { BookingStatus } from '@/types/bookings'
import type { EventStatus } from '@/types/events'

export interface DashboardEventDto {
  id: string
  title: string
  status: EventStatus
  startsAt: string
  capacity: number
  ticketsSold: number
  grossCents: number
  remainingTickets: number
}

export interface DashboardSummaryDto {
  publishedEvents: number
  ticketsSold: number
  grossCents: number
  cancellations: number
  remainingTickets: number
  events: DashboardEventDto[]
}

export interface DailySalesDto {
  date: string
  tickets: number
  grossCents: number
}

export interface EventStatsDto {
  eventId: string
  title: string
  status: EventStatus
  capacity: number
  ticketsSold: number
  grossCents: number
  confirmations: number
  cancellations: number
  remainingTickets: number
  soldPercent: number
  statsUpdatedAt: string | null
  dailySales: DailySalesDto[]
}

export interface OrganizerBookingDto {
  bookingReference: string
  attendeeName: string
  quantity: number
  totalCents: number
  status: BookingStatus
  createdAt: string
}
