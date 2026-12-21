import { Badge } from '@/components/ui/badge'
import { availabilityLevel } from '@/lib/availability'
import { cn } from '@/lib/utils'

export function AvailabilityBadge({ availableTickets }: { availableTickets: number | null }) {
  if (availableTickets === null) return null
  const level = availabilityLevel(availableTickets)

  if (level === 'sold-out') return <Badge variant="destructive">Sold out</Badge>
  return (
    <Badge
      variant="secondary"
      className={cn(level === 'low' && 'bg-amber-100 text-amber-800 dark:bg-amber-900/40 dark:text-amber-200')}
    >
      {availableTickets} left
    </Badge>
  )
}
