import { useMemo } from 'react'
import { useLocation, useNavigate } from 'react-router'
import BlurText from '@/components/bits/BlurText'
import FlexCarousel, { type FlexCarouselItem } from '@/components/bits/FlexCarousel'
import ShinyText from '@/components/bits/ShinyText'
import { formatDateTime, humanize } from '@/lib/format'
import { posterFallback } from '@/lib/posterFallback'
import type { EventDto } from '@/types/events'

export function FeaturedCarousel({ events }: { events: EventDto[] }) {
  const navigate = useNavigate()
  const { pathname, search } = useLocation()

  const items = useMemo<FlexCarouselItem[]>(
    () =>
      events.map((event) => ({
        src: event.posterUrl ?? posterFallback(event.category, event.title),
        alt: event.title,
        title: event.title,
        subtitle: `${humanize(event.category)} · ${formatDateTime(event.startsAt)}`,
      })),
    [events],
  )

  return (
    <section aria-label="Upcoming events" className="space-y-2">
      <div className="space-y-1 text-center">
        <h2 className="text-5xl font-bold tracking-tight sm:text-6xl">
          <BlurText text="Happening next" delay={110} animateBy="words" trigger="load" className="justify-center" />
        </h2>
        <ShinyText
          text="Drag, scroll or tap a poster to open the event"
          color="var(--muted-foreground)"
          shineColor="var(--brand)"
          speed={3.5}
          className="text-xl"
        />
      </div>
      <div className="relative h-[360px] w-full text-foreground sm:h-[440px]">
        <FlexCarousel
          items={items}
          preset="liquid"
          intro="rise"
          cardHeight={0.62}
          gap={18}
          radius={16}
          focusOnClick={false}
          autoplay
          interval={5}
          captureWheel
          onSelect={(index) => void navigate(`/events/${events[index].id}`, { state: { backTo: `${pathname}${search}` } })}
        />
      </div>
    </section>
  )
}
