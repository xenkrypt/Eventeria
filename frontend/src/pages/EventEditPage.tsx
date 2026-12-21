import { Link, useNavigate, useParams } from 'react-router'
import { EventForm } from '@/components/events/EventForm'
import { ErrorState } from '@/components/feedback/ErrorState'
import { PageLoader } from '@/components/feedback/LoadingState'
import { Button } from '@/components/ui/button'
import { useOrganizerEvent, useUpdateEvent } from '@/hooks/useEvents'
import { toFormValues } from '@/schemas/event'

export default function EventEditPage() {
  const { id = '' } = useParams()
  const navigate = useNavigate()
  const event = useOrganizerEvent(id)
  const update = useUpdateEvent(id)

  if (event.isPending) return <PageLoader label="Loading event" />
  if (event.isError) {
    return (
      <div className="mx-auto max-w-2xl space-y-4">
        <ErrorState message={event.error.message} onRetry={() => void event.refetch()} />
        <Button variant="ghost" asChild>
          <Link to="/organizer/events">Back to my events</Link>
        </Button>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Edit event</h1>
        <p className="text-sm text-muted-foreground">{event.data.title}</p>
      </div>
      <EventForm
        initialValues={toFormValues(event.data)}
        submitLabel="Save changes"
        pendingLabel="Saving…"
        isPending={update.isPending}
        capacityLocked={event.data.status === 'PUBLISHED'}
        onSubmit={(input, onError) =>
          update.mutate(input, { onSuccess: () => void navigate('/organizer/events'), onError })
        }
      />
    </div>
  )
}
