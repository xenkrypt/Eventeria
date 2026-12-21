import { useState } from 'react'
import { Link } from 'react-router'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { PosterUpload } from '@/components/events/PosterUpload'
import { FormError } from '@/components/forms/FormError'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { useCategories } from '@/hooks/useEvents'
import { humanize } from '@/lib/format'
import { applyApiErrors } from '@/lib/forms'
import { eventFormSchema, toEventInput, type EventFormValues } from '@/schemas/event'
import type { EventInput } from '@/types/events'

const FIELD_NAMES = ['title', 'description', 'category', 'location', 'startsAt', 'price', 'capacity', 'posterUrl'] as const

interface EventFormProps {
  initialValues: EventFormValues
  submitLabel: string
  pendingLabel: string
  isPending: boolean
  capacityLocked?: boolean
  onSubmit: (input: EventInput, onError: (error: unknown) => void) => void
}

export function EventForm({ initialValues, submitLabel, pendingLabel, isPending, capacityLocked = false, onSubmit }: EventFormProps) {
  const categories = useCategories()
  const [formError, setFormError] = useState<string | null>(null)

  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors },
  } = useForm<EventFormValues>({ resolver: zodResolver(eventFormSchema), defaultValues: initialValues })

  const submit = handleSubmit((values) => {
    setFormError(null)
    onSubmit(toEventInput(values), (error) =>
      setFormError(applyApiErrors(error, setError, FIELD_NAMES, { priceCents: 'price' })),
    )
  })

  return (
    <form onSubmit={submit} noValidate className="space-y-6">
      <FormError message={formError} />

      <FormField label="Title" htmlFor="title" error={errors.title?.message}>
        <Input id="title" aria-invalid={!!errors.title} {...register('title')} />
      </FormField>

      <div className="grid gap-4 sm:grid-cols-2">
        <FormField label="Category" htmlFor="category" error={errors.category?.message}>
          <Controller
            control={control}
            name="category"
            render={({ field }) => (
              <Select value={field.value} onValueChange={field.onChange}>
                <SelectTrigger id="category" className="h-8 w-full" aria-invalid={!!errors.category}>
                  <SelectValue placeholder="Choose a category" />
                </SelectTrigger>
                <SelectContent>
                  {(categories.data ?? []).map((category) => (
                    <SelectItem key={category} value={category}>
                      {humanize(category)}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            )}
          />
        </FormField>
        <FormField label="Location" htmlFor="location" error={errors.location?.message}>
          <Input id="location" aria-invalid={!!errors.location} {...register('location')} />
        </FormField>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <FormField label="Starts at" htmlFor="startsAt" error={errors.startsAt?.message}>
          <Input id="startsAt" type="datetime-local" aria-invalid={!!errors.startsAt} {...register('startsAt')} />
        </FormField>
        <FormField label="Price (₹)" htmlFor="price" error={errors.price?.message} hint="Use 0 for a free event">
          <Input id="price" type="number" min="0" step="0.01" inputMode="decimal" aria-invalid={!!errors.price} {...register('price')} />
        </FormField>
        <FormField
          label="Capacity"
          htmlFor="capacity"
          error={errors.capacity?.message}
          hint={capacityLocked ? 'Locked once an event is published' : undefined}
        >
          <Input
            id="capacity"
            type="number"
            min="1"
            step="1"
            inputMode="numeric"
            readOnly={capacityLocked}
            aria-invalid={!!errors.capacity}
            {...register('capacity')}
          />
        </FormField>
      </div>

      <FormField label="Description" htmlFor="description" error={errors.description?.message}>
        <Textarea id="description" rows={5} aria-invalid={!!errors.description} {...register('description')} />
      </FormField>

      <FormField label="Poster" htmlFor="poster" error={errors.posterUrl?.message}>
        <Controller
          control={control}
          name="posterUrl"
          render={({ field }) => <PosterUpload value={field.value} onChange={field.onChange} />}
        />
      </FormField>

      <div className="flex justify-end gap-3">
        <Button variant="ghost" asChild>
          <Link to="/organizer/events">Cancel</Link>
        </Button>
        <Button type="submit" disabled={isPending}>
          {isPending ? pendingLabel : submitLabel}
        </Button>
      </div>
    </form>
  )
}
