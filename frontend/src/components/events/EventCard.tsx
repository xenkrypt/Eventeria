import { Link, useLocation } from 'react-router'
import { MapPin } from 'lucide-react'
import { AvailabilityBadge } from '@/components/events/AvailabilityBadge'
import { EventPoster } from '@/components/events/EventPoster'
import { PosterSlab } from '@/components/events/PosterSlab'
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
      className="group/card block space-y-3 rounded-2xl pb-2 outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <PosterSlab className="rounded-2xl">
        <EventPoster
          posterUrl={event.posterUrl}
          category={event.category}
          title={event.title}
          className="aspect-[16/11] w-full"
        />
        <div className="glass absolute left-3 top-3 rounded-lg px-2.5 py-1 text-center shadow">
          <div className="text-xs font-semibold uppercase leading-tight text-muted-foreground">{day.month}</div>
          <div className="text-xl font-bold leading-tight">{day.day}</div>
        </div>
        <Badge className="absolute right-3 top-3 border border-white/20 bg-background/70 text-foreground shadow backdrop-blur-md">{formatPrice(event.priceCents)}</Badge>
      </PosterSlab>
      <div className="space-y-1.5 px-1">
        <p className="text-sm font-semibold uppercase tracking-widest text-brand">{humanize(event.category)}</p>
        <h3 className="line-clamp-2 text-2xl font-bold leading-tight transition-colors group-hover/card:text-brand">
          {event.title}
        </h3>
        <p className="text-muted-foreground">{formatDateTime(event.startsAt)}</p>
        <div className="flex items-center justify-between gap-2">
          <p className="flex min-w-0 items-center gap-1 text-muted-foreground">
            <MapPin className="size-3.5 shrink-0" />
            <span className="truncate">{event.location}</span>
          </p>
          <AvailabilityBadge availableTickets={event.availableTickets} />
        </div>
      </div>
    </Link>
  )
}
