import { useNavigate } from 'react-router'
import { EventForm } from '@/components/events/EventForm'
import { useCreateEvent } from '@/hooks/useEvents'
import { emptyEventForm } from '@/schemas/event'

export default function EventCreatePage() {
  const navigate = useNavigate()
  const create = useCreateEvent()

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Create event</h1>
        <p className="text-sm text-muted-foreground">New events start as drafts. Publish them when you are ready.</p>
      </div>
      <EventForm
        initialValues={emptyEventForm}
        submitLabel="Create event"
        pendingLabel="Creating…"
        isPending={create.isPending}
        onSubmit={(input, onError) =>
          create.mutate(input, { onSuccess: () => void navigate('/organizer/events'), onError })
        }
      />
    </div>
  )
}
