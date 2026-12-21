import { Skeleton } from '@/components/ui/skeleton'

export function EventGridSkeleton({ count = 6 }: { count?: number }) {
  return (
    <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3" aria-busy="true" aria-label="Loading events">
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className="space-y-3">
          <Skeleton className="aspect-[16/10] w-full rounded-2xl" />
          <Skeleton className="h-5 w-3/4" />
          <Skeleton className="h-4 w-1/2" />
        </div>
      ))}
    </div>
  )
}

export function PageLoader({ label = 'Loading' }: { label?: string }) {
  return (
    <div className="space-y-4 py-8" aria-busy="true" aria-label={label}>
      <Skeleton className="h-8 w-1/3" />
      <Skeleton className="h-64 w-full rounded-2xl" />
      <Skeleton className="h-4 w-2/3" />
    </div>
  )
}
