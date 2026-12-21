import { Badge } from '@/components/ui/badge'
import { humanize } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { EventStatus } from '@/types/events'

const STYLES: Record<EventStatus, string> = {
  DRAFT: 'bg-amber-100 text-amber-800 dark:bg-amber-900/40 dark:text-amber-200',
  PUBLISHED: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-900/40 dark:text-emerald-200',
  CANCELLED: 'bg-red-100 text-red-800 dark:bg-red-900/40 dark:text-red-200',
}

export function StatusBadge({ status }: { status: EventStatus }) {
  return (
    <Badge variant="secondary" className={cn('border-transparent', STYLES[status])}>
      {humanize(status)}
    </Badge>
  )
}
