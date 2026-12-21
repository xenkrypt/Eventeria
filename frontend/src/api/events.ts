import { request } from '@/api/client'
import type { Page } from '@/types/api'
import type { EventDto, EventFilters, EventInput, PosterUploadResponse } from '@/types/events'

export const PAGE_SIZE = 12

export const listEvents = (filters: EventFilters) =>
  request<Page<EventDto>>('/api/events', {
    query: {
      q: filters.q,
      category: filters.category,
      location: filters.location,
      from: filters.from,
      to: filters.to,
      page: filters.page - 1,
      size: PAGE_SIZE,
    },
  })

export const getEvent = (id: string) => request<EventDto>(`/api/events/${id}`)

export const listCategories = () => request<string[]>('/api/events/categories')

export const listOrganizerEvents = () => request<EventDto[]>('/api/organizer/events')

export const getOrganizerEvent = (id: string) => request<EventDto>(`/api/organizer/events/${id}`)

export const createEvent = (input: EventInput) =>
  request<EventDto>('/api/events', { method: 'POST', body: input })

export const updateEvent = (id: string, input: EventInput) =>
  request<EventDto>(`/api/events/${id}`, { method: 'PUT', body: input })

export const publishEvent = (id: string) =>
  request<EventDto>(`/api/events/${id}/publish`, { method: 'POST' })

export const uploadPoster = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request<PosterUploadResponse>('/api/uploads/posters', { method: 'POST', formData })
}
