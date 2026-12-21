import { EventCard } from '@/components/events/EventCard'
import { EventFilters } from '@/components/events/EventFilters'
import { FeaturedCarousel } from '@/components/events/FeaturedCarousel'
import { Pagination } from '@/components/events/Pagination'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { EventGridSkeleton } from '@/components/feedback/LoadingState'
import { Button } from '@/components/ui/button'
import { useDiscoveryFilters } from '@/hooks/useDiscoveryFilters'
import { useCategories, useEvents } from '@/hooks/useEvents'

const FEATURED_COUNT = 8

export default function DiscoveryPage() {
  const { filters, hasFilters, setFilters, setPage, clearFilters } = useDiscoveryFilters()
  const categories = useCategories()
  const events = useEvents(filters)

  const data = events.data
  const showFeatured = !hasFilters && filters.page === 1 && data !== undefined && data.content.length > 0
  const featured = showFeatured ? data.content.slice(0, FEATURED_COUNT) : []
  const gridEvents = data ? data.content : []

  return (
    <div className="space-y-8">
      <h1 className="sr-only">Upcoming events</h1>
      {featured.length > 0 && <FeaturedCarousel events={featured} />}

      <EventFilters
        filters={filters}
        categories={categories.data ?? []}
        hasFilters={hasFilters}
        onChange={setFilters}
        onClear={clearFilters}
      />

      {events.isPending && <EventGridSkeleton />}

      {events.isError && <ErrorState message={events.error.message} onRetry={() => void events.refetch()} />}

      {data && data.totalElements === 0 && (
        <EmptyState
          title={hasFilters ? 'No events match your filters' : 'No upcoming events yet'}
          description={
            hasFilters ? 'Try a different search or clear the filters.' : 'Check back soon for new events.'
          }
          action={hasFilters ? <Button onClick={clearFilters}>Clear filters</Button> : undefined}
        />
      )}

      {data && data.totalElements > 0 && filters.page > data.totalPages && (
        <EmptyState
          title="That page does not exist"
          description={`There ${data.totalPages === 1 ? 'is only 1 page' : `are only ${data.totalPages} pages`} of results.`}
          action={<Button onClick={() => setPage(1)}>Go to the first page</Button>}
        />
      )}

      {data && data.totalElements > 0 && filters.page <= data.totalPages && (
        <section aria-label="Events" className="space-y-6">
          <p className="text-sm text-muted-foreground" aria-live="polite">
            {data.totalElements} {data.totalElements === 1 ? 'event' : 'events'}
          </p>
          {gridEvents.length > 0 && (
            <div className="grid gap-x-6 gap-y-10 sm:grid-cols-2 lg:grid-cols-3">
              {gridEvents.map((event) => (
                <EventCard key={event.id} event={event} />
              ))}
            </div>
          )}
          <Pagination page={filters.page} totalPages={data.totalPages} onPageChange={setPage} />
        </section>
      )}
    </div>
  )
}
