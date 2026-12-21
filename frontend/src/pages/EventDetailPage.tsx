import { Link, useLocation, useParams } from 'react-router'
import { ArrowLeft, CalendarDays, MapPin, Pencil, Wallet } from 'lucide-react'
import { ApiError } from '@/api/client'
import { useAuth } from '@/auth/useAuth'
import { EventPoster } from '@/components/events/EventPoster'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageLoader } from '@/components/feedback/LoadingState'
import { ReservePanel } from '@/components/reservations/ReservePanel'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { useEvent } from '@/hooks/useEvents'
import { AVAILABILITY_REFRESH_MS } from '@/lib/availability'
import { formatDateTime, formatPrice, humanize } from '@/lib/format'

function backLink(state: unknown): string {
  if (typeof state === 'object' && state !== null && 'backTo' in state && typeof state.backTo === 'string') {
    return state.backTo
  }
  return '/'
}

export default function EventDetailPage() {
  const { id = '' } = useParams()
  const { state } = useLocation()
  const { user } = useAuth()
  const event = useEvent(id, AVAILABILITY_REFRESH_MS)

  const back = (
    <Link to={backLink(state)} className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground">
      <ArrowLeft className="size-4" /> All events
    </Link>
  )

  if (event.isPending) return <PageLoader label="Loading event" />

  if (!event.data) {
    if (event.error instanceof ApiError && event.error.status === 404) {
      return (
        <div className="space-y-6">
          {back}
          <EmptyState
            title="Event not found"
            description="It may have been removed or is not published yet."
            action={
              <Button asChild>
                <Link to="/">Browse events</Link>
              </Button>
            }
          />
        </div>
      )
    }
    return (
      <div className="space-y-6">
        {back}
        <ErrorState message={event.error?.message ?? 'Unable to load this event.'} onRetry={() => void event.refetch()} />
      </div>
    )
  }

  const data = event.data
  const isOwner = user?.id === data.organizerId

  return (
    <article className="space-y-8">
      {back}
      <EventPoster
        posterUrl={data.posterUrl}
        category={data.category}
        title={data.title}
        className="aspect-[21/9] w-full rounded-3xl"
      />
      <div className="grid gap-8 lg:grid-cols-[2fr_1fr]">
        <div className="space-y-4">
          <Badge variant="secondary">{humanize(data.category)}</Badge>
          <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">{data.title}</h1>
          {data.description ? (
            <p className="whitespace-pre-line leading-relaxed text-muted-foreground">{data.description}</p>
          ) : (
            <p className="text-muted-foreground">No description provided.</p>
          )}
        </div>
        <aside className="h-fit space-y-4 rounded-2xl border p-6">
          <dl className="space-y-4 text-sm">
            <div className="flex gap-3">
              <CalendarDays className="mt-0.5 size-5 shrink-0 text-violet-600" />
              <div>
                <dt className="text-muted-foreground">Date and time</dt>
                <dd className="font-medium">{formatDateTime(data.startsAt)}</dd>
              </div>
            </div>
            <div className="flex gap-3">
              <MapPin className="mt-0.5 size-5 shrink-0 text-violet-600" />
              <div>
                <dt className="text-muted-foreground">Venue</dt>
                <dd className="font-medium">{data.location}</dd>
              </div>
            </div>
            <div className="flex gap-3">
              <Wallet className="mt-0.5 size-5 shrink-0 text-violet-600" />
              <div>
                <dt className="text-muted-foreground">Price</dt>
                <dd className="font-medium">{formatPrice(data.priceCents)}</dd>
              </div>
            </div>
          </dl>
          <ReservePanel event={data} />
          {isOwner && (
            <Button variant="outline" className="w-full" asChild>
              <Link to={`/organizer/events/${data.id}/edit`}>
                <Pencil /> Edit event
              </Link>
            </Button>
          )}
        </aside>
      </div>
    </article>
  )
}
