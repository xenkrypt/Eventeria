import { formatCountdown } from '@/lib/format'
import { cn } from '@/lib/utils'

const URGENT_BELOW_MS = 60_000

export function HoldCountdown({ remainingMs }: { remainingMs: number }) {
  return (
    <div className="rounded-xl bg-muted px-4 py-3 text-center">
      <p className="text-xs text-muted-foreground">Your tickets are held for</p>
      <p
        role="timer"
        className={cn('text-3xl font-bold tabular-nums', remainingMs < URGENT_BELOW_MS && 'text-destructive')}
      >
        {formatCountdown(remainingMs)}
      </p>
    </div>
  )
}
