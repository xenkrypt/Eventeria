import { Bar, BarChart, CartesianGrid, XAxis, YAxis } from 'recharts'
import { ChartContainer, ChartTooltip, ChartTooltipContent, type ChartConfig } from '@/components/ui/chart'
import type { DailySalesDto } from '@/types/analytics'

const config = { tickets: { label: 'Tickets', color: 'var(--primary)' } } satisfies ChartConfig

const formatTick = (date: string) =>
  new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short' }).format(new Date(`${date}T00:00:00`))

export function SalesChart({ days }: { days: DailySalesDto[] }) {
  return (
    <ChartContainer config={config} className="aspect-auto h-64 w-full" role="img" aria-label="Tickets sold per day">
      <BarChart data={days} margin={{ left: 0, right: 8, top: 8 }}>
        <CartesianGrid vertical={false} />
        <XAxis dataKey="date" tickFormatter={formatTick} tickLine={false} axisLine={false} minTickGap={24} />
        <YAxis allowDecimals={false} tickLine={false} axisLine={false} width={32} />
        <ChartTooltip content={<ChartTooltipContent labelFormatter={(label) => formatTick(String(label))} />} />
        <Bar dataKey="tickets" fill="var(--color-tickets)" radius={4} />
      </BarChart>
    </ChartContainer>
  )
}
