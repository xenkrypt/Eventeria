import { Badge } from '@/components/ui/badge'
import { humanize } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { BookingStatus } from '@/types/bookings'

const STYLES: Record<BookingStatus, string> = {
  CONFIRMED: 'bg-emerald-100 text-emerald-800 dark:bg-emerald-900/40 dark:text-emerald-200',
  CANCELLED: 'bg-red-100 text-red-800 dark:bg-red-900/40 dark:text-red-200',
}

export function BookingStatusBadge({ status }: { status: BookingStatus }) {
  return (
    <Badge variant="secondary" className={cn('border-transparent', STYLES[status])}>
      {humanize(status)}
    </Badge>
  )
}
