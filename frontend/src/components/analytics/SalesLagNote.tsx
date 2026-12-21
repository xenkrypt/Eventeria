import { Info } from 'lucide-react'
import { formatDateTime } from '@/lib/format'

/** `updatedAt` is null when nothing has been recorded yet, and left out where there is no single timestamp to show. */
export function SalesLagNote({ updatedAt }: { updatedAt?: string | null }) {
  return (
    <p className="flex items-start gap-2 text-sm text-muted-foreground">
      <Info className="mt-0.5 size-4 shrink-0" aria-hidden />
      <span>
        Sales figures update asynchronously and may lag behind by a few seconds. Remaining tickets are always live.{' '}
        {updatedAt && `Last updated ${formatDateTime(updatedAt)}.`}
        {updatedAt === null && 'No sales have been recorded yet.'}
      </span>
    </p>
  )
}
