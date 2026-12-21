import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { getDashboardSummary, getEventStats, listEventBookings } from '@/api/analytics'

export const ANALYTICS_POLL_MS = 10_000
export const SALES_CHART_DAYS = 30

const live = { refetchInterval: ANALYTICS_POLL_MS, refetchOnWindowFocus: 'always' } as const

export const analyticsKeys = {
  summary: ['analytics', 'summary'] as const,
  stats: (eventId: string) => ['analytics', 'stats', eventId] as const,
  bookings: (eventId: string, page: number) => ['analytics', 'bookings', eventId, page] as const,
}

export const useDashboardSummary = () =>
  useQuery({ queryKey: analyticsKeys.summary, queryFn: getDashboardSummary, ...live })

export const useEventStats = (eventId: string) =>
  useQuery({
    queryKey: analyticsKeys.stats(eventId),
    queryFn: () => getEventStats(eventId, SALES_CHART_DAYS),
    retry: false,
    ...live,
  })

export const useEventBookings = (eventId: string, page: number, size: number) =>
  useQuery({
    queryKey: analyticsKeys.bookings(eventId, page),
    queryFn: () => listEventBookings(eventId, page, size),
    placeholderData: keepPreviousData,
    retry: false,
    ...live,
  })
