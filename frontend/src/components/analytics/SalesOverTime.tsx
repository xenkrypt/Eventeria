import { SalesChart } from '@/components/analytics/SalesChart'
import { SALES_CHART_DAYS } from '@/hooks/useAnalytics'
import type { EventStatsDto } from '@/types/analytics'

export function SalesOverTime({ stats }: { stats: EventStatsDto }) {
  const hasSales = stats.confirmations > 0
  return (
    <section aria-labelledby="sales-heading" className="rounded-2xl border p-4">
      <h2 id="sales-heading" className="font-semibold">
        Tickets sold per day
      </h2>
      <p className="mb-4 text-sm text-muted-foreground">Last {SALES_CHART_DAYS} days, net of cancellations.</p>
      {hasSales ? (
        <SalesChart days={stats.dailySales} />
      ) : (
        <p className="flex h-40 items-center justify-center rounded-xl border border-dashed text-sm text-muted-foreground">
          No sales yet. Bookings will appear here as they come in.
        </p>
      )}
    </section>
  )
}
