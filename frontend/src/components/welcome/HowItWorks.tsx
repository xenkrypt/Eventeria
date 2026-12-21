import type { CSSProperties } from 'react'
import type { LucideIcon } from 'lucide-react'
import { BarChart3, CalendarPlus, QrCode, Search, Ticket } from 'lucide-react'

interface Step {
  icon: LucideIcon
  title: string
  text: string
}

const ATTENDEE_STEPS: Step[] = [
  { icon: Search, title: 'Discover', text: 'Search upcoming events by category, place and date.' },
  { icon: Ticket, title: 'Book your seat', text: 'Hold tickets while you check out, so nobody takes your spot.' },
  { icon: QrCode, title: 'Show your ticket', text: 'Get a digital ticket in My tickets, ready at the door.' },
]

const ORGANIZER_STEPS: Step[] = [
  { icon: CalendarPlus, title: 'Create & publish', text: 'Add a poster, price and capacity, then go live.' },
  { icon: BarChart3, title: 'Track sales live', text: 'See tickets sold, revenue and bookings update as they happen.' },
]

function StepGrid({ heading, steps }: { heading: string; steps: Step[] }) {
  return (
    <div className="space-y-4">
      <h2 className="text-center text-3xl font-bold">{heading}</h2>
      <ul className="grid gap-4 sm:grid-cols-[repeat(auto-fit,minmax(14rem,1fr))]">
        {steps.map(({ icon: Icon, title, text }, index) => (
          <li
            key={title}
            style={{ '--delay': `${index * 120}ms` } as CSSProperties}
            className="glass animate-rise-in space-y-2 rounded-2xl p-5 transition-transform duration-300 hover:-translate-y-1"
          >
            <span className="flex size-10 items-center justify-center rounded-xl bg-brand/15 text-brand">
              <Icon className="size-5" />
            </span>
            <h3 className="text-2xl font-bold">{title}</h3>
            <p className="text-muted-foreground">{text}</p>
          </li>
        ))}
      </ul>
    </div>
  )
}

export function HowItWorks() {
  return (
    <section aria-label="How Eventeria works" className="space-y-10">
      <StepGrid heading="For attendees" steps={ATTENDEE_STEPS} />
      <StepGrid heading="For organizers" steps={ORGANIZER_STEPS} />
    </section>
  )
}
