import { Link } from 'react-router'
import { ArrowRight, MapPin } from 'lucide-react'
import { EventPoster } from '@/components/events/EventPoster'
import { Button } from '@/components/ui/button'
import { formatDateTime, formatPrice, humanize } from '@/lib/format'
import type { EventDto } from '@/types/events'

export function FeaturedBanner({ event }: { event: EventDto }) {
  return (
    <section
      aria-label="Next upcoming event"
      className="relative isolate overflow-hidden rounded-3xl bg-slate-900 text-white"
    >
      <EventPoster
        posterUrl={event.posterUrl}
        category={event.category}
        title={event.title}
        className="absolute inset-0 -z-20 size-full opacity-70"
      />
      <div className="absolute inset-0 -z-10 bg-gradient-to-r from-slate-950/90 via-slate-950/60 to-transparent" />
      <div className="max-w-2xl space-y-4 p-8 sm:p-12">
        <span className="inline-block rounded-full bg-white/15 px-3 py-1 text-xs font-semibold uppercase tracking-wider backdrop-blur">
          Next up · {humanize(event.category)}
        </span>
        <h2 className="text-3xl font-bold leading-tight sm:text-4xl">{event.title}</h2>
        <p className="flex flex-wrap items-center gap-x-4 gap-y-1 text-sm text-white/85">
          <span>{formatDateTime(event.startsAt)}</span>
          <span className="flex items-center gap-1">
            <MapPin className="size-4" />
            {event.location}
          </span>
          <span>{formatPrice(event.priceCents)}</span>
        </p>
        <Button size="lg" variant="secondary" asChild>
          <Link to={`/events/${event.id}`} state={{ backTo: '/' }}>
            View event <ArrowRight />
          </Link>
        </Button>
      </div>
    </section>
  )
}
