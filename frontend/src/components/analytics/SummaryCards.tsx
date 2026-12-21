import { Armchair, Ban, IndianRupee, Ticket } from 'lucide-react'
import { StatCard } from '@/components/analytics/StatCard'
import { formatPrice } from '@/lib/format'
import type { DashboardSummaryDto } from '@/types/analytics'

export function SummaryCards({ summary }: { summary: DashboardSummaryDto }) {
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      <StatCard label="Tickets sold" value={String(summary.ticketsSold)} icon={Ticket} />
      <StatCard label="Gross sales" value={formatPrice(summary.grossCents)} icon={IndianRupee} />
      <StatCard label="Remaining tickets" value={String(summary.remainingTickets)} icon={Armchair} hint="Live count" />
      <StatCard label="Cancellations" value={String(summary.cancellations)} icon={Ban} />
    </div>
  )
}
