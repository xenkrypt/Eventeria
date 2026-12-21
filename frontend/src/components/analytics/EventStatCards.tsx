import { Armchair, IndianRupee, Percent, Ticket } from 'lucide-react'
import { StatCard } from '@/components/analytics/StatCard'
import { formatPrice } from '@/lib/format'
import type { EventStatsDto } from '@/types/analytics'

export function EventStatCards({ stats }: { stats: EventStatsDto }) {
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      <StatCard label="Tickets sold" value={String(stats.ticketsSold)} icon={Ticket} hint={`${stats.confirmations} bookings`} />
      <StatCard label="Gross sales" value={formatPrice(stats.grossCents)} icon={IndianRupee} hint={`${stats.cancellations} cancelled`} />
      <StatCard
        label="Remaining capacity"
        value={String(stats.remainingTickets)}
        icon={Armchair}
        hint={`of ${stats.capacity} · live count`}
      />
      <StatCard label="Capacity sold" value={`${stats.soldPercent}%`} icon={Percent} />
    </div>
  )
}
