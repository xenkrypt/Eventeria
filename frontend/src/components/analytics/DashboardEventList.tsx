import { Link } from 'react-router'
import { ChartColumn } from 'lucide-react'
import { SoldProgress } from '@/components/analytics/SoldProgress'
import { StatusBadge } from '@/components/events/StatusBadge'
import { Button } from '@/components/ui/button'
import { formatDateTime, formatPrice } from '@/lib/format'
import type { DashboardEventDto } from '@/types/analytics'

export function DashboardEventList({ events }: { events: DashboardEventDto[] }) {
  return (
    <ul className="space-y-3">
      {events.map((event) => (
        <li key={event.id} className="grid gap-4 rounded-2xl border p-4 md:grid-cols-[minmax(0,1.5fr)_minmax(0,1fr)_auto_auto] md:items-center">
          <div className="min-w-0 space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="truncate font-semibold">{event.title}</h2>
              <StatusBadge status={event.status} />
            </div>
            <p className="text-sm text-muted-foreground">{formatDateTime(event.startsAt)}</p>
          </div>
          <SoldProgress sold={event.ticketsSold} capacity={event.capacity} />
          <p className="text-sm md:text-right">
            <span className="font-semibold">{formatPrice(event.grossCents)}</span>
            <span className="block text-xs text-muted-foreground">{event.remainingTickets} remaining</span>
          </p>
          <Button variant="outline" asChild>
            <Link to={`/organizer/events/${event.id}/analytics`}>
              <ChartColumn /> Analytics
            </Link>
          </Button>
        </li>
      ))}
    </ul>
  )
}
