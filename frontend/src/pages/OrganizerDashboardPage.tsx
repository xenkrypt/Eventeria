import { Link } from 'react-router'
import { Plus } from 'lucide-react'
import { DashboardEventList } from '@/components/analytics/DashboardEventList'
import { SalesLagNote } from '@/components/analytics/SalesLagNote'
import { SummaryCards } from '@/components/analytics/SummaryCards'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { useDashboardSummary } from '@/hooks/useAnalytics'

export default function OrganizerDashboardPage() {
  const summary = useDashboardSummary()

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Dashboard</h1>
        <p className="text-sm text-muted-foreground">
          {summary.data ? `${summary.data.publishedEvents} published events` : 'Sales across your events.'}
        </p>
      </div>

      {summary.isPending && (
        <div className="space-y-3" aria-busy="true" aria-label="Loading dashboard">
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            {[0, 1, 2, 3].map((key) => (
              <Skeleton key={key} className="h-24 rounded-2xl" />
            ))}
          </div>
          <Skeleton className="h-28 w-full rounded-2xl" />
        </div>
      )}

      {summary.isError && <ErrorState message={summary.error.message} onRetry={() => void summary.refetch()} />}

      {summary.data?.events.length === 0 && (
        <EmptyState
          title="No events yet"
          description="Create your first event to start tracking sales here."
          action={
            <Button asChild>
              <Link to="/organizer/events/new">
                <Plus /> Create event
              </Link>
            </Button>
          }
        />
      )}

      {summary.data && summary.data.events.length > 0 && (
        <>
          <SummaryCards summary={summary.data} />
          <SalesLagNote />
          <DashboardEventList events={summary.data.events} />
        </>
      )}
    </div>
  )
}
