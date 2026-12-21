import { z } from 'zod'
import { centsToInput, toDateTimeLocal } from '@/lib/format'
import type { EventDto, EventInput } from '@/types/events'

export const eventFormSchema = z.object({
  title: z.string().trim().min(1, 'Title is required').max(200, 'Title is too long'),
  description: z.string().max(5000, 'Description is too long'),
  category: z.string().min(1, 'Choose a category'),
  location: z.string().trim().min(1, 'Location is required').max(200, 'Location is too long'),
  startsAt: z
    .string()
    .min(1, 'Start time is required')
    .refine((value) => new Date(value).getTime() > Date.now(), 'Start time must be in the future'),
  price: z
    .string()
    .trim()
    .refine((value) => value !== '' && Number(value) >= 0, 'Price must be 0 or more'),
  capacity: z
    .string()
    .trim()
    .refine((value) => Number.isInteger(Number(value)) && Number(value) > 0, 'Capacity must be a whole number above 0'),
  posterUrl: z.string(),
})

export type EventFormValues = z.infer<typeof eventFormSchema>

export const emptyEventForm: EventFormValues = {
  title: '',
  description: '',
  category: '',
  location: '',
  startsAt: '',
  price: '0',
  capacity: '100',
  posterUrl: '',
}

export const toFormValues = (event: EventDto): EventFormValues => ({
  title: event.title,
  description: event.description ?? '',
  category: event.category,
  location: event.location,
  startsAt: toDateTimeLocal(event.startsAt),
  price: centsToInput(event.priceCents),
  capacity: String(event.capacity),
  posterUrl: event.posterUrl ?? '',
})

export const toEventInput = (values: EventFormValues): EventInput => ({
  title: values.title.trim(),
  description: values.description.trim(),
  category: values.category,
  location: values.location.trim(),
  startsAt: new Date(values.startsAt).toISOString(),
  posterUrl: values.posterUrl,
  priceCents: Math.round(Number(values.price) * 100),
  capacity: Number(values.capacity),
})
