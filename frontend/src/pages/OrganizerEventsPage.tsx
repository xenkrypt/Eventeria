import { Link } from 'react-router'
import { CalendarDays, ChartColumn, MapPin, Pencil, Plus } from 'lucide-react'
import { EventPoster } from '@/components/events/EventPoster'
import { StatusBadge } from '@/components/events/StatusBadge'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { Skeleton } from '@/components/ui/skeleton'
import { Button } from '@/components/ui/button'
import { useOrganizerEvents, usePublishEvent } from '@/hooks/useEvents'
import { formatDateTime, formatPrice } from '@/lib/format'

export default function OrganizerEventsPage() {
  const events = useOrganizerEvents()
  const publish = usePublishEvent()

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">My events</h1>
          <p className="text-sm text-muted-foreground">Drafts stay private until you publish them.</p>
        </div>
        <Button asChild>
          <Link to="/organizer/events/new">
            <Plus /> Create event
          </Link>
        </Button>
      </div>

      {publish.isError && (
        <p role="alert" className="rounded-lg border border-destructive/30 bg-destructive/5 px-3 py-2 text-sm text-destructive">
          {publish.error.message}
        </p>
      )}

      {events.isPending && (
        <div className="space-y-3" aria-busy="true" aria-label="Loading your events">
          {[0, 1, 2].map((key) => (
            <Skeleton key={key} className="h-28 w-full rounded-2xl" />
          ))}
        </div>
      )}

      {events.isError && <ErrorState message={events.error.message} onRetry={() => void events.refetch()} />}

      {events.data?.length === 0 && (
        <EmptyState
          title="You have not created any events"
          description="Create your first event and publish it when it is ready."
          action={
            <Button asChild>
              <Link to="/organizer/events/new">Create event</Link>
            </Button>
          }
        />
      )}

      {events.data && events.data.length > 0 && (
        <ul className="space-y-3">
          {events.data.map((event) => (
            <li key={event.id} className="flex flex-col gap-4 rounded-2xl border p-4 sm:flex-row sm:items-center">
              <EventPoster
                posterUrl={event.posterUrl}
                category={event.category}
                title={event.title}
                className="aspect-[16/10] w-full shrink-0 rounded-xl sm:w-40"
              />
              <div className="min-w-0 flex-1 space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <h2 className="truncate text-lg font-semibold">{event.title}</h2>
                  <StatusBadge status={event.status} />
                </div>
                <p className="flex items-center gap-1 text-sm text-muted-foreground">
                  <CalendarDays className="size-4" /> {formatDateTime(event.startsAt)} · {formatPrice(event.priceCents)}
                </p>
                <p className="flex items-center gap-1 text-sm text-muted-foreground">
                  <MapPin className="size-4" /> {event.location}
                </p>
              </div>
              <div className="flex shrink-0 flex-wrap gap-2">
                {event.status === 'PUBLISHED' && (
                  <Button variant="ghost" asChild>
                    <Link to={`/events/${event.id}`}>View</Link>
                  </Button>
                )}
                <Button variant="outline" asChild>
                  <Link to={`/organizer/events/${event.id}/analytics`}>
                    <ChartColumn /> Analytics
                  </Link>
                </Button>
                <Button variant="outline" asChild>
                  <Link to={`/organizer/events/${event.id}/edit`}>
                    <Pencil /> Edit
                  </Link>
                </Button>
                {event.status === 'DRAFT' && (
                  <Button disabled={publish.isPending} onClick={() => publish.mutate(event.id)}>
                    {publish.isPending && publish.variables === event.id ? 'Publishing…' : 'Publish'}
                  </Button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
