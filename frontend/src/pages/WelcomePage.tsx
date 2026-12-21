import { Link } from 'react-router'
import { FeaturedCarousel } from '@/components/events/FeaturedCarousel'
import { HowItWorks } from '@/components/welcome/HowItWorks'
import { WelcomeHero } from '@/components/welcome/WelcomeHero'
import { Button } from '@/components/ui/button'
import { useEvents } from '@/hooks/useEvents'

const FEATURED_COUNT = 8
const FIRST_PAGE = { q: '', category: '', location: '', from: '', to: '', page: 1 }

export default function WelcomePage() {
  const events = useEvents(FIRST_PAGE)
  const featured = events.data?.content.slice(0, FEATURED_COUNT) ?? []

  return (
    <div className="space-y-16">
      <WelcomeHero />
      {featured.length > 0 && <FeaturedCarousel events={featured} />}
      <HowItWorks />
      <section className="glass space-y-4 rounded-3xl p-10 text-center">
        <h2 className="text-4xl font-bold">Ready to find your next event?</h2>
        <div className="flex flex-wrap justify-center gap-3">
          <Button size="lg" className="h-11 px-5 text-lg" asChild>
            <Link to="/signup">Create a free account</Link>
          </Button>
          <Button size="lg" variant="ghost" className="h-11 px-5 text-lg" asChild>
            <Link to="/login">I already have one</Link>
          </Button>
        </div>
      </section>
    </div>
  )
}
