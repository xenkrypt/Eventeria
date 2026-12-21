import { Link } from 'react-router'
import { ShieldAlert } from 'lucide-react'
import { Button } from '@/components/ui/button'

export default function NotAllowedPage() {
  return (
    <div className="flex flex-col items-center py-20 text-center">
      <ShieldAlert className="mb-4 size-12 text-amber-500" />
      <h1 className="text-2xl font-bold">You are not allowed to view this page</h1>
      <p className="mt-2 max-w-md text-muted-foreground">
        This area is only available to organizer accounts. Sign in with an organizer account to continue.
      </p>
      <Button className="mt-6" asChild>
        <Link to="/events">Back to events</Link>
      </Button>
    </div>
  )
}
