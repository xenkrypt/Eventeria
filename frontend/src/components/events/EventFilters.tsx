import { MapPin, Search, X } from 'lucide-react'
import { DebouncedInput } from '@/components/forms/DebouncedInput'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { humanize } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { EventFilters as Filters } from '@/types/events'

interface EventFiltersProps {
  filters: Filters
  categories: string[]
  hasFilters: boolean
  onChange: (patch: Partial<Omit<Filters, 'page'>>) => void
  onClear: () => void
}

function Chip({ active, onClick, children }: { active: boolean; onClick: () => void; children: string }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={cn(
        'shrink-0 rounded-full border px-4 py-1.5 text-sm font-medium transition-colors',
        active ? 'border-transparent bg-foreground text-background' : 'hover:bg-muted',
      )}
    >
      {children}
    </button>
  )
}

export function EventFilters({ filters, categories, hasFilters, onChange, onClear }: EventFiltersProps) {
  return (
    <div className="space-y-4">
      <div className="grid gap-3 md:grid-cols-[2fr_1.5fr_1fr_1fr_auto]">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <DebouncedInput
            type="search"
            aria-label="Search events"
            placeholder="Search events"
            className="h-10 pl-9"
            value={filters.q}
            onCommit={(q) => onChange({ q })}
          />
        </div>
        <div className="relative">
          <MapPin className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <DebouncedInput
            aria-label="Filter by location"
            placeholder="Location"
            className="h-10 pl-9"
            value={filters.location}
            onCommit={(location) => onChange({ location })}
          />
        </div>
        <Input
          type="date"
          aria-label="From date"
          className="h-10"
          value={filters.from}
          max={filters.to || undefined}
          onChange={(event) => onChange({ from: event.target.value })}
        />
        <Input
          type="date"
          aria-label="To date"
          className="h-10"
          value={filters.to}
          min={filters.from || undefined}
          onChange={(event) => onChange({ to: event.target.value })}
        />
        <Button variant="ghost" className="h-10" disabled={!hasFilters} onClick={onClear}>
          <X /> Clear
        </Button>
      </div>

      <div className="-mx-4 flex gap-2 overflow-x-auto px-4 pb-1" role="group" aria-label="Categories">
        <Chip active={filters.category === ''} onClick={() => onChange({ category: '' })}>
          All
        </Chip>
        {categories.map((category) => (
          <Chip key={category} active={filters.category === category} onClick={() => onChange({ category })}>
            {humanize(category)}
          </Chip>
        ))}
      </div>
    </div>
  )
}
