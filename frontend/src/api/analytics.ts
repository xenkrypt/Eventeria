import { request } from '@/api/client'
import type { DashboardSummaryDto, EventStatsDto, OrganizerBookingDto } from '@/types/analytics'
import type { Page } from '@/types/api'

export const getDashboardSummary = () => request<DashboardSummaryDto>('/api/organizer/dashboard/summary')

export const getEventStats = (eventId: string, days: number) =>
  request<EventStatsDto>(`/api/organizer/events/${eventId}/stats`, { query: { days } })

export const listEventBookings = (eventId: string, page: number, size: number) =>
  request<Page<OrganizerBookingDto>>(`/api/organizer/events/${eventId}/bookings`, {
    query: { page: page - 1, size },
  })
