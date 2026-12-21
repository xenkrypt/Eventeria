import { availabilityLevel } from '@/lib/availability'
import { cn } from '@/lib/utils'

export function AvailabilityNotice({ available }: { available: number }) {
  const level = availabilityLevel(available)
  const text =
    level === 'sold-out'
      ? 'Sold out'
      : `${available} ${available === 1 ? 'ticket' : 'tickets'} left`

  return (
    <div>
      <p className={cn('font-semibold', level === 'sold-out' && 'text-destructive')}>{text}</p>
      {level === 'low' && <p className="text-xs text-amber-700 dark:text-amber-300">Selling fast, book soon.</p>}
    </div>
  )
}
