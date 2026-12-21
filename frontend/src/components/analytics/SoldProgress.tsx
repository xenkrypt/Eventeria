interface SoldProgressProps {
  sold: number
  capacity: number
}

export function SoldProgress({ sold, capacity }: SoldProgressProps) {
  const percent = capacity > 0 ? Math.min(100, Math.max(0, (sold / capacity) * 100)) : 0
  return (
    <div className="space-y-1">
      <div
        role="progressbar"
        aria-label="Tickets sold"
        aria-valuemin={0}
        aria-valuemax={capacity}
        aria-valuenow={sold}
        className="h-2 overflow-hidden rounded-full bg-muted"
      >
        <div className="h-full rounded-full bg-primary transition-[width]" style={{ width: `${percent}%` }} />
      </div>
      <p className="text-xs text-muted-foreground">
        {sold} of {capacity} sold
      </p>
    </div>
  )
}
