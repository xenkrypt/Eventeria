import { Link } from 'react-router'
import { ArrowRight } from 'lucide-react'
import symbol from '@/assets/eventeria-symbol.png'
import BlurText from '@/components/bits/BlurText'
import { Button } from '@/components/ui/button'

export function WelcomeHero() {
  return (
    <section className="mx-auto flex max-w-3xl flex-col items-center gap-5 pt-4 text-center">
      <img src={symbol} alt="" className="animate-float-soft h-24 w-auto drop-shadow-lg" />
      <h1 className="text-6xl font-bold leading-[0.95] tracking-tight sm:text-8xl">
        <BlurText text="Every event, one ticket away." delay={110} animateBy="words" trigger="load" className="justify-center" />
      </h1>
      <p className="animate-rise-in max-w-xl text-2xl text-muted-foreground [--delay:700ms]">
        Eventeria is where you discover concerts, fests, workshops and conferences, book your seat in seconds and walk in
        with a digital ticket. Organizing? Publish events and watch sales come in live.
      </p>
      <div className="animate-rise-in flex flex-wrap justify-center gap-3 [--delay:900ms]">
        <Button size="lg" className="h-11 px-5 text-lg" asChild>
          <Link to="/signup">
            Get started <ArrowRight />
          </Link>
        </Button>
        <Button size="lg" variant="outline" className="h-11 px-5 text-lg" asChild>
          <Link to="/events">Browse events</Link>
        </Button>
      </div>
    </section>
  )
}
