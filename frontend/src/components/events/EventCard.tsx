import { Link, useLocation } from 'react-router'
import { MapPin } from 'lucide-react'
import { AvailabilityBadge } from '@/components/events/AvailabilityBadge'
import { EventPoster } from '@/components/events/EventPoster'
import { Badge } from '@/components/ui/badge'
import { formatDateTime, formatDay, formatPrice, humanize } from '@/lib/format'
import type { EventDto } from '@/types/events'

export function EventCard({ event }: { event: EventDto }) {
  const { pathname, search } = useLocation()
  const day = formatDay(event.startsAt)

  return (
    <Link
      to={`/events/${event.id}`}
      state={{ backTo: `${pathname}${search}` }}
      className="group block overflow-hidden rounded-2xl border bg-card transition hover:-translate-y-0.5 hover:shadow-lg"
    >
      <div className="relative">
        <EventPoster
          posterUrl={event.posterUrl}
          category={event.category}
          title={event.title}
          className="aspect-[16/10] w-full transition duration-300 group-hover:scale-[1.02]"
        />
        <div className="absolute left-3 top-3 rounded-lg bg-background px-2.5 py-1 text-center shadow">
          <div className="text-[10px] font-semibold uppercase leading-tight text-muted-foreground">{day.month}</div>
          <div className="text-lg font-bold leading-tight">{day.day}</div>
        </div>
        <Badge className="absolute right-3 top-3 bg-background text-foreground shadow">{formatPrice(event.priceCents)}</Badge>
      </div>
      <div className="space-y-2 p-4">
        <p className="text-xs font-medium uppercase tracking-wide text-violet-600 dark:text-violet-400">
          {humanize(event.category)}
        </p>
        <h3 className="line-clamp-2 text-lg font-semibold leading-snug">{event.title}</h3>
        <p className="text-sm text-muted-foreground">{formatDateTime(event.startsAt)}</p>
        <div className="flex items-center justify-between gap-2">
          <p className="flex min-w-0 items-center gap-1 text-sm text-muted-foreground">
            <MapPin className="size-3.5 shrink-0" />
            <span className="truncate">{event.location}</span>
          </p>
          <AvailabilityBadge availableTickets={event.availableTickets} />
        </div>
      </div>
    </Link>
  )
}
