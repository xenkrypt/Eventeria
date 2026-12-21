import { Link, useParams } from 'react-router'
import { ArrowLeft, ExternalLink, Pencil } from 'lucide-react'
import { EventStatCards } from '@/components/analytics/EventStatCards'
import { RecentBookings } from '@/components/analytics/RecentBookings'
import { SalesLagNote } from '@/components/analytics/SalesLagNote'
import { SalesOverTime } from '@/components/analytics/SalesOverTime'
import { StatusBadge } from '@/components/events/StatusBadge'
import { ErrorState } from '@/components/feedback/ErrorState'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { ApiError } from '@/api/client'
import { useEventStats } from '@/hooks/useAnalytics'

export default function EventAnalyticsPage() {
  const { id = '' } = useParams()
  const stats = useEventStats(id)
  const unavailable = stats.error instanceof ApiError && (stats.error.status === 403 || stats.error.status === 404)

  return (
    <div className="space-y-6">
      <Button variant="ghost" asChild className="-ml-3">
        <Link to="/organizer/dashboard">
          <ArrowLeft /> Dashboard
        </Link>
      </Button>

      {stats.isPending && (
        <div className="space-y-3" aria-busy="true" aria-label="Loading analytics">
          <Skeleton className="h-9 w-64" />
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            {[0, 1, 2, 3].map((key) => (
              <Skeleton key={key} className="h-24 rounded-2xl" />
            ))}
          </div>
          <Skeleton className="h-72 w-full rounded-2xl" />
        </div>
      )}

      {stats.isError && (
        <ErrorState message={stats.error.message} onRetry={unavailable ? undefined : () => void stats.refetch()} />
      )}

      {stats.data && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="min-w-0 space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="truncate text-2xl font-bold tracking-tight">{stats.data.title}</h1>
                <StatusBadge status={stats.data.status} />
              </div>
              <p className="text-sm text-muted-foreground">Sales analytics</p>
            </div>
            <div className="flex flex-wrap gap-2">
              {stats.data.status === 'PUBLISHED' && (
                <Button variant="outline" asChild>
                  <Link to={`/events/${id}`}>
                    <ExternalLink /> Public page
                  </Link>
                </Button>
              )}
              <Button variant="outline" asChild>
                <Link to={`/organizer/events/${id}/edit`}>
                  <Pencil /> Edit
                </Link>
              </Button>
            </div>
          </div>

          <EventStatCards stats={stats.data} />
          <SalesLagNote updatedAt={stats.data.statsUpdatedAt} />
          <SalesOverTime stats={stats.data} />
          <RecentBookings eventId={id} />
        </>
      )}
    </div>
  )
}
